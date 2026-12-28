package com.example.ui.components

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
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
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.FontDownload
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.CircularProgressIndicator
import com.example.BuildConfig
import com.example.data.update.AppUpdateController
import com.example.data.update.AppUpdateState
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.style.TextOverflow
import com.example.data.cloud.CloudSyncUiState
import com.example.engine.pine.IndicatorRenderModel
import com.example.engine.pine.PineTechnicalLib
import com.example.i18n.AppLanguage
import com.example.i18n.LocalStrings
import com.example.model.SymbolMeta
import com.example.ui.theme.AppFontOption
import com.example.ui.theme.AppIconPack
import com.example.ui.theme.DegenPalette
import com.example.ui.theme.DegenThemePresets
import com.example.ui.theme.IconPackStyle
import com.example.ui.theme.LocalBaseSystemFontScale
import com.example.ui.theme.LocalDegenColors
import com.example.ui.theme.LocalIconPack
import com.example.ui.theme.ThemePresetCategory
import com.example.ui.theme.ThemePresetSpec
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import com.example.ui.theme.SavedCustomPalette
import com.example.ui.theme.SavedCustomPaletteCodec
import com.example.util.CompatTime
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.roundToInt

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
    onDismiss: () -> Unit,
    onUpdateRule: (AlertRuleEntity, String, Double?) -> Unit = { _, _, _ -> },
    onClearEvents: () -> Unit = {},
    alertSoundEnabled: Boolean = true,
    alertVibrateEnabled: Boolean = true,
    onCloneRule: (AlertRuleEntity) -> Unit = {},
    onToggleAllRules: (Boolean) -> Unit = {},
    onClearPausedRules: () -> Unit = {},
    telegramConfig: TelegramConfigState = TelegramConfigState(),
    onOpenAlertChannelsSettings: () -> Unit = {},
    backgroundAlertsEnabled: Boolean = true,
    onSetBackgroundAlertsEnabled: (Boolean) -> Unit = {}
) {
    BackHandler { onDismiss() }
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current
    val iconPack = LocalIconPack.current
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
                    Icon(iconPack.close, contentDescription = "Close", tint = palette.textSecondary)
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
                            iconPack.alerts,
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
                                    Icon(iconPack.close, contentDescription = "Clear", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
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
                            Text(strings.useLivePrice, style = MaterialTheme.typography.labelSmall, color = palette.info)
                        }
                    }
                    Button(
                        onClick = {
                            val p = targetPriceText.replace(',', '.').toDoubleOrNull()
                            if (p != null && p > 0.0) {
                                if (!notifGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                                onAddPriceAlert(condition, p)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                        modifier = Modifier.testTag("add_alert_button")
                    ) {
                        Icon(iconPack.alerts, contentDescription = strings.addPriceAlert, modifier = Modifier.size(18.dp))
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
                                Text(strings.useLivePrice, style = MaterialTheme.typography.labelSmall, color = palette.info)
                            }
                        }
                        Button(
                            onClick = {
                                val thresh = indThresholdText.replace(',', '.').toDoubleOrNull() ?: return@Button
                                if (!notifGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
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
                            Icon(iconPack.alerts, contentDescription = strings.alertCreateBtn, modifier = Modifier.size(18.dp))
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
                                        .border(1.dp, palette.info.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                                        .clickable {
                                            indThresholdText = valStr
                                            indCondition = presetCond
                                        }
                                        .padding(vertical = 5.dp, horizontal = 4.dp)
                                ) {
                                    Text(label, style = MaterialTheme.typography.labelSmall, color = palette.info, fontWeight = FontWeight.Bold)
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
                                if (!notifGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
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
                            Icon(iconPack.alerts, contentDescription = strings.alertCreateBtn, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.add, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            val channelBadges = buildList {
                if (telegramConfig.isConfigured && telegramConfig.enabled) add("Telegram")
                if (webhookUrl.isNotBlank()) add("Webhook")
                if (alertSoundEnabled) add(strings.alertSoundLabel)
                if (alertVibrateEnabled) add(strings.alertVibrateLabel)
            }.joinToString(" · ").ifBlank { strings.telegramStatusInactive }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("alerts_channels_summary_card")
                    .clip(RoundedCornerShape(10.dp))
                    .background(palette.card)
                    .border(1.dp, palette.border.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        text = strings.alertsChannelsTitle,
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = channelBadges,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = onOpenAlertChannelsSettings,
                    modifier = Modifier.testTag("alerts_open_channels_settings_button")
                ) {
                    Text(strings.alertsConfigureChannelsBtn, style = MaterialTheme.typography.labelSmall, color = palette.accent)
                }
            }

            Spacer(Modifier.height(6.dp))
            SettingsToggleRow(
                title = strings.backgroundAlertsLabel,
                subtitle = strings.backgroundAlertsSub,
                checked = backgroundAlertsEnabled,
                onCheckedChange = { next ->
                    onSetBackgroundAlertsEnabled(next)
                    if (next && !notifGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                },
                modifier = Modifier.testTag("alerts_background_monitor_toggle")
            )

            val ignoringBatteryOpt = remember(context) {
                runCatching {
                    val pm = context.getSystemService(android.content.Context.POWER_SERVICE) as? PowerManager
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        pm?.isIgnoringBatteryOptimizations(context.packageName) == true
                    } else true
                }.getOrDefault(true)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("alerts_battery_optimization_card")
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.card)
                        .border(1.dp, palette.border.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = strings.batteryOptimizationTitle,
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (ignoringBatteryOpt) strings.batteryUnrestrictedBadge else strings.batteryRestrictedBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (ignoringBatteryOpt) palette.bull else palette.warning,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = strings.batteryOptimizationSub,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    }
                                )
                            }
                        },
                        modifier = Modifier.testTag("alerts_battery_settings_button")
                    ) {
                        Text(strings.batterySettingsBtn, style = MaterialTheme.typography.labelSmall, color = palette.accent)
                    }
                }
            }
            Text(
                text = strings.manualAlertsOnlyNote,
                style = MaterialTheme.typography.labelSmall,
                color = palette.textMuted,
                modifier = Modifier.padding(top = 6.dp, start = 2.dp, end = 2.dp)
            )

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
                        r.lastTriggeredAtMs != null -> palette.warning
                        else -> palette.textMuted
                    }
                    val badgeBg = when {
                        isDraw -> palette.accent.copy(alpha = 0.2f)
                        isInd -> palette.info.copy(alpha = 0.2f)
                        else -> palette.warning.copy(alpha = 0.2f)
                    }
                    val badgeFg = when {
                        isDraw -> palette.accent
                        isInd -> palette.info
                        else -> palette.warning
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
                            r.customMessage?.trim()?.takeIf { it.isNotEmpty() }?.let { note ->
                                Text(
                                    text = note,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary,
                                    maxLines = 2
                                )
                            }
                        }
                        if (!isDraw && r.thresholdPrice != null) {
                            IconButton(
                                onClick = { editingRule = r },
                                modifier = Modifier.testTag("edit_alert_${r.id}")
                            ) {
                                Icon(iconPack.edit, contentDescription = strings.editAlertTitle, tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                            }
                        }
                        IconButton(
                            onClick = { onCloneRule(r) },
                            modifier = Modifier.testTag("clone_alert_${r.id}")
                        ) {
                            Icon(iconPack.copy, contentDescription = strings.alertCloneDesc, tint = palette.info, modifier = Modifier.size(17.dp))
                        }
                        Switch(
                            checked = r.enabled,
                            onCheckedChange = { onToggleRule(r) },
                            colors = SwitchDefaults.colors(checkedThumbColor = palette.onAccent, checkedTrackColor = palette.accent)
                        )
                        IconButton(
                            onClick = { onDeleteRule(r.id) },
                            modifier = Modifier.testTag("delete_alert_${r.id}")
                        ) {
                            Icon(iconPack.delete, contentDescription = "Delete alert", tint = palette.bear, modifier = Modifier.size(18.dp))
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
                .imePadding()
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
                    modifier = Modifier
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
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
    onSetPositionColors: (Long, Long, Long) -> Unit = { _, _, _ -> },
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
    initialTab: Int = 0,
    logBadgeCount: Int = 0,
    onOpenLogFromMenu: () -> Unit = {},
    onSetMagnetMode: (MagnetMode) -> Unit = { onSetCrosshairMagnet(it.isEnabled) },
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
    onTestTelegramConnection: (draftToken: String?, draftChatId: String?) -> Unit = { _, _ -> },
    // Alert notifications & Webhook configuration
    alertSoundEnabled: Boolean = true,
    alertVibrateEnabled: Boolean = true,
    webhookUrl: String = "",
    onSetAlertSound: (Boolean) -> Unit = {},
    onSetAlertVibrate: (Boolean) -> Unit = {},
    onSaveWebhook: (String) -> Unit = {},
    onTestWebhook: (String) -> Unit = {},
    // Full-screen Settings Overhaul callbacks
    onApplyCustomPalette: (
        accentHex: Long,
        bgHex: Long,
        gridHex: Long,
        bullHex: Long,
        bearHex: Long,
        textHex: Long
    ) -> Unit = { _, _, _, _, _, _ -> },
    onSaveCustomPalette: (
        name: String,
        accentHex: Long,
        bgHex: Long,
        gridHex: Long,
        bullHex: Long,
        bearHex: Long,
        textHex: Long
    ) -> Unit = { _, _, _, _, _, _, _ -> },
    onApplySavedPalette: (SavedCustomPalette) -> Unit = {},
    onDeleteSavedPalette: (String) -> Unit = {},
    onSetFontFamily: (String) -> Unit = {},
    onSetAppFontScale: (Float) -> Unit = {},
    onSetChartFontScale: (Float) -> Unit = {},
    onSetIconPack: (String) -> Unit = {},
    onSetAutoSaveIntervalMinutes: (Int) -> Unit = {},
    onManualSaveSession: () -> Unit = {},
    activeAlertCount: Int = 0,
    onOpenAlertsManager: () -> Unit = {},
    backgroundAlertsEnabled: Boolean = true,
    onSetBackgroundAlertsEnabled: (Boolean) -> Unit = {},
    cloudSync: CloudSyncUiState = CloudSyncUiState(),
    onCloudSignIn: () -> Unit = {},
    onCloudSyncNow: () -> Unit = {},
    onCloudSignOut: () -> Unit = {},
    onSetCloudAutoSync: (Boolean) -> Unit = {}
) {
    BackHandler { onDismiss() }
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current
    val iconPack = LocalIconPack.current
    val clipboard = LocalClipboardManager.current

    // 6 clean category tabs: 0=General, 1=Chart, 2=Style, 3=Data, 4=Alerts, 5=More
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 5)) }
    var searchQuery by remember { mutableStateOf("") }
    var geminiKeyDraft by remember { mutableStateOf("") }
    var revealGeminiKey by remember { mutableStateOf(false) }
    var settingsWebhookDraft by remember(webhookUrl) { mutableStateOf(webhookUrl) }

    // All collapsible sections default to collapsed (false) so each tab is clean & scannable.
    // Search automatically expands any matching section across all tabs.
    var chartElementsExpanded by remember { mutableStateOf(false) }
    var chartMagnetExpanded by remember { mutableStateOf(false) }
    var chartLayoutExpanded by remember { mutableStateOf(false) }

    var themesExpanded by remember { mutableStateOf(false) }
    var quickColorsExpanded by remember { mutableStateOf(false) }
    var customPaletteExpanded by remember { mutableStateOf(false) }
    var iconPackExpanded by remember { mutableStateOf(false) }
    var fontsExpanded by remember { mutableStateOf(false) }
    var textSizeExpanded by remember { mutableStateOf(false) }

    var languageExpanded by remember { mutableStateOf(false) }
    var streamHistoryExpanded by remember { mutableStateOf(false) }
    var connectorsExpanded by remember { mutableStateOf(false) }
    var geminiAiExpanded by remember { mutableStateOf(false) }
    var cacheCleanupExpanded by remember { mutableStateOf(false) }

    var alertsTelegramExpanded by remember { mutableStateOf(false) }
    var alertsNotificationsExpanded by remember { mutableStateOf(false) }

    var cloudSyncExpanded by remember { mutableStateOf(true) }
    var autosaveExpanded by remember { mutableStateOf(false) }
    var backupJsonExpanded by remember { mutableStateOf(false) }

    var licenseExpanded by remember { mutableStateOf(false) }
    var creditsExpanded by remember { mutableStateOf(false) }

    val settingsContext = LocalContext.current
    var deviceTimeZoneId by remember { mutableStateOf(TimeZone.getDefault().id) }
    DisposableEffect(settingsContext) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                deviceTimeZoneId = TimeZone.getDefault().id
            }
        }
        val filter = IntentFilter(Intent.ACTION_TIMEZONE_CHANGED)
        ContextCompat.registerReceiver(
            settingsContext,
            receiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        onDispose {
            runCatching { settingsContext.unregisterReceiver(receiver) }
        }
    }
    val deviceTimeZone = remember(deviceTimeZoneId) { TimeZone.getDefault() }
    val deviceTimeZoneDisplay = remember(deviceTimeZoneId) {
        CompatTime.formatDeviceTimeZoneDisplay(deviceTimeZone)
    }
    val deviceTimeZoneOffset = remember(deviceTimeZoneId) {
        CompatTime.formatUtcOffsetLabel(deviceTimeZone)
    }

    val allProviders = remember(customProviders) {
        ProviderCatalog.builtInProviders + customProviders.mapNotNull {
            ProviderCatalog.findSpec(it.providerId, customProviders)
        }
    }

    val q = searchQuery.trim()
    val isSearching = q.isNotBlank()
    fun showTab(tabIndex: Int): Boolean = isSearching || selectedTab == tabIndex
    fun matches(vararg labels: String): Boolean =
        !isSearching || labels.any { it.contains(q, ignoreCase = true) }

    val activeFontOption = remember(prefs.fontFamilyId) { AppFontOption.fromId(prefs.fontFamilyId) }
    val activeIconPackStyle = remember(prefs.iconPackId) { IconPackStyle.fromId(prefs.iconPackId) }
    val activeIconPackLabel = if (strings.language == AppLanguage.ES) activeIconPackStyle.labelEs else activeIconPackStyle.labelEn
    val saveTimeFmt = remember(deviceTimeZoneId) {
        SimpleDateFormat("dd/MM HH:mm:ss", Locale.getDefault()).apply {
            timeZone = deviceTimeZone
        }
    }

    val settingsTabs = listOf(
        Triple(0, strings.settingsTabGeneral, iconPack.navMenuSelected),
        Triple(1, strings.settingsTabChart, iconPack.candleChart),
        Triple(2, strings.settingsTabStyle, iconPack.palette),
        Triple(3, strings.settingsTabData, iconPack.brokersHub),
        Triple(4, if (strings.language == AppLanguage.ES) "Alertas" else "Alerts", iconPack.alerts),
        Triple(5, if (strings.language == AppLanguage.ES) "Varios" else "More", Icons.Rounded.MoreHoriz)
    )

    Surface(
        color = palette.bgVoid,
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .testTag("fullscreen_settings_screen")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Fixed Full-Screen Top Bar + Search + Dedicated Category Tabs
            Surface(
                color = palette.surface,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier
                                    .sizeIn(minWidth = 48.dp, minHeight = 48.dp)
                                    .clip(RoundedCornerShape(iconPack.style.cornerRadius))
                                    .background(palette.card)
                                    .border(1.dp, palette.border, RoundedCornerShape(iconPack.style.cornerRadius))
                                    .testTag("close_settings_button")
                            ) {
                                Icon(
                                    imageVector = iconPack.back,
                                    contentDescription = strings.cancelLabel,
                                    tint = palette.textPrimary
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.settingsTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${activeFontOption.label} · $activeIconPackLabel",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.accent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(palette.accentDim)
                                .border(1.dp, palette.accent.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = strings.paletteSyncedBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(strings.settingsSearchHint, style = MaterialTheme.typography.bodySmall, color = palette.textMuted) },
                        leadingIcon = { Icon(iconPack.search, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(18.dp)) },
                        trailingIcon = if (searchQuery.isNotBlank()) {
                            {
                                IconButton(onClick = { searchQuery = "" }, modifier = Modifier.testTag("settings_search_clear")) {
                                    Icon(iconPack.close, contentDescription = strings.cancelLabel, tint = palette.textSecondary, modifier = Modifier.size(16.dp))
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

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        settingsTabs.forEach { (idx, label, tabIcon) ->
                            val sel = !isSearching && selectedTab == idx
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("settings_tab_$idx")
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (sel) palette.accentDim else palette.card)
                                    .border(1.dp, if (sel) palette.accent else palette.border, RoundedCornerShape(10.dp))
                                    .clickable {
                                        searchQuery = ""
                                        selectedTab = idx
                                    }
                                    .padding(horizontal = 11.dp, vertical = 7.dp)
                            ) {
                                Icon(
                                    imageVector = tabIcon,
                                    contentDescription = null,
                                    tint = if (sel) palette.accent else palette.textSecondary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (sel) palette.accent else palette.textSecondary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
            HorizontalDivider(color = palette.border.copy(alpha = 0.7f))

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                var renderedCount = 0

                // ── TAB 0: General (Google Account, Pine Script & Local Backup) ──
                if (showTab(0)) {
                    val isEs = strings.language == AppLanguage.ES
                    val showGoogleAccount = matches(
                        strings.cloudSyncTitle, strings.cloudSyncSignInBtn,
                        "google", "cuenta", "account", "perfil", "profile", "sesión", "session", "login"
                    )
                    val showPineCard = matches(strings.pineSettingsCardTitle, "pine", "script", "studio")
                    val showAutosave = matches(strings.autosaveTitle, strings.autosaveSub, "autosave", "autoguardado", "guardado", "intervalo", "respaldo")
                    val showBackup = matches(strings.backupTitle, strings.backupSub, strings.exportBackupBtn, strings.importBackupBtn, strings.settingsSecBackupJson, "backup", "json", "pine", "respaldo")

                    if (showGoogleAccount) {
                        renderedCount++
                        val user = cloudSync.user
                        val isConnected = user != null
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("google_account_header_card")
                                .clip(RoundedCornerShape(iconPack.style.cornerRadius))
                                .background(palette.surface)
                                .border(
                                    1.dp,
                                    if (isConnected) palette.bull.copy(alpha = 0.5f) else palette.border,
                                    RoundedCornerShape(iconPack.style.cornerRadius)
                                )
                                .padding(14.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                GoogleAccountAvatar(
                                    photoUrl = user?.photoUrl.orEmpty(),
                                    displayName = user?.displayName.orEmpty().ifBlank { user?.email.orEmpty() },
                                    size = 46.dp
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (user != null) {
                                            user.displayName.ifBlank { user.email.ifBlank { strings.cloudSyncStatusConnected } }
                                        } else {
                                            if (isEs) "Cuenta Google" else "Google Account"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = palette.textPrimary,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (user != null) {
                                            user.email.ifBlank { strings.cloudSyncStatusConnected }
                                        } else {
                                            if (isEs) "Inicia sesión para respaldar en la nube" else "Sign in to back up to the cloud"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (isConnected) {
                                    TextButton(
                                        onClick = {
                                            searchQuery = ""
                                            cloudSyncExpanded = true
                                            selectedTab = 5
                                        },
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("account_open_sync_tab_btn")
                                    ) {
                                        Text(
                                            text = if (isEs) "Sync" else "Sync",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = palette.accent,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            if (!isConnected) {
                                Button(
                                    onClick = onCloudSignIn,
                                    enabled = !cloudSync.isSigningIn,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.accent,
                                        contentColor = palette.onAccent
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .testTag("general_google_signin_btn")
                                ) {
                                    if (cloudSync.isSigningIn) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = palette.onAccent
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.AccountCircle,
                                            contentDescription = strings.cloudSyncSignInBtn,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = strings.cloudSyncSignInBtn,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            if (!cloudSync.errorMessage.isNullOrBlank()) {
                                Text(
                                    text = cloudSync.errorMessage,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.bear
                                )
                            }
                        }
                    }

                    if (showPineCard) {
                        SettingsGroupCaption(if (isEs) "ESTUDIO DE SCRIPTS" else "SCRIPT STUDIO")
                        renderedCount++
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 58.dp)
                                .testTag("open_pine_manager_from_settings")
                                .clip(RoundedCornerShape(iconPack.style.cornerRadius))
                                .background(palette.surface)
                                .border(1.dp, palette.border, RoundedCornerShape(iconPack.style.cornerRadius))
                                .clickable { onOpenPineManager() }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(iconPack.pineCode, contentDescription = null, tint = palette.accent, modifier = Modifier.size(22.dp))
                                Text(
                                    text = strings.pineSettingsCardTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(iconPack.nextArrow, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                        }
                    }

                    if (showAutosave || showBackup) {
                        SettingsGroupCaption(if (isEs) "RESPALDO LOCAL Y SESIÓN" else "LOCAL BACKUP & SESSION")
                    }

                    if (showAutosave) {
                        renderedCount++
                        CollapsibleSettingsSection(
                            title = strings.autosaveTitle,
                            icon = iconPack.autosave,
                            expanded = isSearching || autosaveExpanded,
                            onToggle = { autosaveExpanded = !autosaveExpanded },
                            sectionId = "backup_autosave",
                            summaryBadge = if (prefs.autoSaveIntervalMinutes == 0) strings.autosaveOffLabel else "${prefs.autoSaveIntervalMinutes}m"
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("autosave_settings_card")
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(palette.card)
                                    .padding(12.dp)
                            ) {
                                Text(strings.autosaveSub, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf(0, 1, 5, 15, 30).forEach { minutes ->
                                        val sel = prefs.autoSaveIntervalMinutes == minutes
                                        val label = if (minutes == 0) strings.autosaveOffLabel else "${minutes}m"
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 48.dp)
                                                .testTag("autosave_interval_$minutes")
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(if (sel) palette.accentDim else palette.bgVoid)
                                                .border(1.dp, if (sel) palette.accent else palette.border, RoundedCornerShape(8.dp))
                                                .clickable { onSetAutoSaveIntervalMinutes(minutes) }
                                                .padding(horizontal = 4.dp, vertical = 8.dp)
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (sel) palette.accent else palette.textSecondary,
                                                fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }

                                val lastSavedText = if (prefs.lastAutoSavedAtMs > 0L) {
                                    saveTimeFmt.format(Date(prefs.lastAutoSavedAtMs))
                                } else {
                                    strings.autosaveNeverLabel
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${strings.autosaveLastSavedLabel}: $lastSavedText",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("autosave_last_saved_label")
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Button(
                                        onClick = onManualSaveSession,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = palette.accent,
                                            contentColor = palette.onAccent
                                        ),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("autosave_manual_save_btn")
                                    ) {
                                        Icon(iconPack.save, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text(strings.autosaveManualBtn, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    if (showBackup) {
                        renderedCount++
                        CollapsibleSettingsSection(
                            title = strings.settingsSecBackupJson,
                            icon = iconPack.save,
                            expanded = isSearching || backupJsonExpanded,
                            onToggle = { backupJsonExpanded = !backupJsonExpanded },
                            sectionId = "backup_json_collections",
                            summaryBadge = "JSON"
                        ) {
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
                                            .heightIn(min = 48.dp)
                                            .testTag("export_backup_button")
                                    ) {
                                        Icon(iconPack.copy, contentDescription = strings.exportBackupBtn, tint = palette.accent, modifier = Modifier.size(16.dp))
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
                                            .heightIn(min = 48.dp)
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
                                            .heightIn(min = 48.dp)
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
                                            .heightIn(min = 48.dp)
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
                                            .heightIn(min = 48.dp)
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
                                            .heightIn(min = 48.dp)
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
                                        .heightIn(min = 48.dp)
                                        .testTag("import_pine_clipboard_button")
                                ) {
                                    Icon(iconPack.pineCode, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.pineImportScriptBtn, color = palette.accent, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // ── TAB 1: Chart & Scales (collapsed accordions) ─────────────
                if (showTab(1)) {
                    SettingsGroupCaption(
                        if (strings.language == AppLanguage.ES) "LIENZO Y COMPORTAMIENTO" else "CANVAS & BEHAVIOR"
                    )
                    val showGridToggle = matches(strings.showGridLabel, "grid", "cuadrícula", strings.settingsSecChartElements)
                    val showVolToggle = matches(strings.showVolumeLabel, "vol", "volumen", strings.settingsSecChartElements)
                    val showCountToggle = matches(strings.showCountdownLabel, "countdown", "cuenta", strings.settingsSecChartElements)
                    val showHudToggle = matches(strings.showHudLabel, "hud", "ema", "setup", strings.settingsSecChartElements)
                    val showWatermarkToggle = matches(strings.showWatermarkLabel, "watermark", "marca", strings.settingsSecChartElements)

                    if (showGridToggle || showVolToggle || showCountToggle || showHudToggle || showWatermarkToggle) {
                        val activeElements = listOf(prefs.showGrid, prefs.showVolume, prefs.showCountdown, prefs.showLegendHud, prefs.showWatermark).count { it }
                        CollapsibleSettingsSection(
                            title = strings.settingsSecChartElements,
                            icon = iconPack.candleChart,
                            expanded = isSearching || chartElementsExpanded,
                            onToggle = { chartElementsExpanded = !chartElementsExpanded },
                            sectionId = "chart_elements",
                            summaryBadge = "$activeElements/5"
                        ) {
                            if (showGridToggle) {
                                renderedCount++
                                SettingsToggleRow(strings.showGridLabel, null, prefs.showGrid, onSetShowGrid)
                            }
                            if (showVolToggle) {
                                renderedCount++
                                SettingsToggleRow(strings.showVolumeLabel, null, prefs.showVolume, onSetShowVolume)
                            }
                            if (showCountToggle) {
                                renderedCount++
                                SettingsToggleRow(strings.showCountdownLabel, null, prefs.showCountdown, onSetShowCountdown)
                            }
                            if (showHudToggle) {
                                renderedCount++
                                SettingsToggleRow(strings.showHudLabel, null, prefs.showLegendHud, onSetShowLegendHud)
                            }
                            if (showWatermarkToggle) {
                                renderedCount++
                                SettingsToggleRow(
                                    title = strings.showWatermarkLabel,
                                    subtitle = null,
                                    checked = prefs.showWatermark,
                                    onCheckedChange = onSetShowWatermark,
                                    modifier = Modifier.testTag("settings_watermark_toggle")
                                )
                            }
                        }
                    }

                    val showAutoTimeZone = matches(
                        strings.timezoneAutoLabel,
                        strings.timezoneAutoSub,
                        deviceTimeZoneDisplay,
                        "zona",
                        "horaria",
                        "hora",
                        "timezone",
                        "time zone",
                        "utc",
                        "reloj"
                    )
                    if (showAutoTimeZone) {
                        renderedCount++
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.card)
                                .border(1.dp, palette.border, RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                                .testTag("settings_auto_timezone_row"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(palette.accentDim),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Schedule,
                                    contentDescription = strings.timezoneAutoLabel,
                                    tint = palette.accent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.timezoneAutoLabel,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = strings.timezoneAutoSub,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(4.dp))
                                Surface(
                                    color = palette.bgVoid,
                                    shape = RoundedCornerShape(6.dp),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, palette.border)
                                ) {
                                    Text(
                                        text = deviceTimeZoneDisplay,
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = activeFontOption.monoFamily),
                                        color = palette.accent,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }

                    val showMagnet = matches(strings.magnetModeLabel, strings.crosshairMagnetLabel, "magnet", "imán", "ohlc", strings.settingsSecChartMagnet)
                    if (showMagnet) {
                        renderedCount++
                        val magnetBadge = when (prefs.resolvedMagnetMode) {
                            MagnetMode.OFF -> strings.magnetOffLabel
                            MagnetMode.WEAK -> strings.magnetWeakLabel
                            MagnetMode.STRONG -> strings.magnetStrongLabel
                        }
                        CollapsibleSettingsSection(
                            title = strings.settingsSecChartMagnet,
                            icon = iconPack.ruler,
                            expanded = isSearching || chartMagnetExpanded,
                            onToggle = { chartMagnetExpanded = !chartMagnetExpanded },
                            sectionId = "chart_magnet",
                            summaryBadge = magnetBadge
                        ) {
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
                    }

                    val showSyncDrawings = matches(strings.syncDrawingsBySymbolLabel, strings.syncDrawingsBySymbolSub, "sync", "dibujo", "símbolo", strings.settingsSecChartLayout)
                    val showFullscreen = matches(strings.fullScreenModeLabel, strings.fullScreenModeSub, "fullscreen", "immersive", "pantalla", strings.settingsSecChartLayout)
                    if (showSyncDrawings || showFullscreen) {
                        val layoutBadge = when {
                            prefs.fullScreenImmersive -> "Full"
                            prefs.syncDrawingsBySymbol -> "Sync"
                            else -> null
                        }
                        CollapsibleSettingsSection(
                            title = strings.settingsSecChartLayout,
                            icon = iconPack.navMenuSelected,
                            expanded = isSearching || chartLayoutExpanded,
                            onToggle = { chartLayoutExpanded = !chartLayoutExpanded },
                            sectionId = "chart_layout",
                            summaryBadge = layoutBadge
                        ) {
                            if (showSyncDrawings) {
                                renderedCount++
                                SettingsToggleRow(
                                    title = strings.syncDrawingsBySymbolLabel,
                                    subtitle = strings.syncDrawingsBySymbolSub,
                                    checked = prefs.syncDrawingsBySymbol,
                                    onCheckedChange = onSetSyncDrawingsBySymbol,
                                    modifier = Modifier.testTag("settings_sync_drawings_symbol_toggle")
                                )
                            }
                            if (showFullscreen) {
                                renderedCount++
                                SettingsToggleRow(
                                    title = strings.fullScreenModeLabel,
                                    subtitle = strings.fullScreenModeSub,
                                    checked = prefs.fullScreenImmersive,
                                    onCheckedChange = onSetFullScreenImmersive
                                )
                            }
                        }
                    }

                    val showResetVisual = matches(strings.settingsResetChartDefaults, "reset", "default", "restaurar", "gráfico", "chart")
                    if (showResetVisual) {
                        renderedCount++
                        Spacer(Modifier.height(2.dp))
                        OutlinedButton(
                            onClick = onResetChartVisualDefaults,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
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

                // ── TAB 2: Style, Colors, Icons & Typography ──────────────────
                if (showTab(2)) {
                    val showDarkMode = matches(strings.themeModeLabel, strings.darkModeBtn, strings.lightModeBtn, "dark", "light", "oscuro", "claro", strings.settingsSecThemes)
                    val presetQueryMatch = isSearching && DegenThemePresets.presets.any {
                        it.labelEs.contains(q, ignoreCase = true) ||
                            it.labelEn.contains(q, ignoreCase = true) ||
                            it.id.contains(q, ignoreCase = true)
                    }
                    val showThemePresets = presetQueryMatch || matches(
                        strings.themePresetsLabel,
                        "preset", "tema", "theme", "paleta", "palette",
                        "linux", "dracula", "catppuccin", "tokyo", "gruvbox",
                        "solarized", "kanagawa", "nord", "tradingview",
                        "amoled", "gold", "mono", "sepia", "oled", "bloomberg"
                    )

                    // Direct 1-tap Light/Dark mode bar at top of Style (primary home since header toggle was removed)
                    if (showDarkMode) {
                        renderedCount++
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(iconPack.style.cornerRadius))
                                .background(palette.surface)
                                .border(1.dp, palette.border.copy(alpha = 0.75f), RoundedCornerShape(iconPack.style.cornerRadius))
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = strings.themeModeLabel,
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(
                                    Triple(true, strings.darkModeBtn, iconPack.darkMode),
                                    Triple(false, strings.lightModeBtn, iconPack.lightMode)
                                ).forEach { (darkOpt, label, modeIcon) ->
                                    val sel = prefs.isDarkMode == darkOpt
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
                                            .testTag("theme_mode_${if (darkOpt) "dark" else "light"}")
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (sel) palette.accentDim else palette.card)
                                            .border(1.dp, if (sel) palette.accent else palette.border, RoundedCornerShape(10.dp))
                                            .clickable { onSetDarkMode(darkOpt) }
                                            .padding(vertical = 10.dp, horizontal = 8.dp)
                                    ) {
                                        Icon(
                                            imageVector = modeIcon,
                                            contentDescription = null,
                                            tint = if (sel) palette.accent else palette.textSecondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (sel) palette.accent else palette.textSecondary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    SettingsGroupCaption(
                        if (strings.language == AppLanguage.ES) "TEMAS Y PALETA" else "THEMES & PALETTE"
                    )

                    if (showThemePresets) {
                        val activePreset = DegenThemePresets.presets.firstOrNull { it.id == prefs.themePresetId }
                        val presetTitle = activePreset?.let { if (strings.language == AppLanguage.ES) it.labelEs else it.labelEn }
                            ?: if (prefs.themePresetId == "CUSTOM") strings.themeCustomLabel else prefs.themePresetId
                        var paletteFilter by remember { mutableStateOf(ThemePaletteFilter.ALL) }
                        val filteredPresets = remember(paletteFilter, q, isSearching) {
                            val byCat = when (paletteFilter) {
                                ThemePaletteFilter.ALL -> DegenThemePresets.presets
                                ThemePaletteFilter.DARK -> DegenThemePresets.presets.filter { it.isDark }
                                ThemePaletteFilter.LIGHT -> DegenThemePresets.presets.filter { !it.isDark }
                            }
                            if (isSearching && presetQueryMatch) {
                                byCat.filter {
                                    it.labelEs.contains(q, ignoreCase = true) ||
                                        it.labelEn.contains(q, ignoreCase = true) ||
                                        it.id.contains(q, ignoreCase = true)
                                }.ifEmpty { byCat }
                            } else {
                                byCat
                            }
                        }

                        CollapsibleSettingsSection(
                            title = strings.themePresetsLabel,
                            icon = iconPack.palette,
                            expanded = isSearching || themesExpanded,
                            onToggle = { themesExpanded = !themesExpanded },
                            sectionId = "appearance_themes",
                            summaryBadge = "$presetTitle · ${DegenThemePresets.presets.size}"
                        ) {
                            renderedCount++
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(palette.card)
                                    .padding(12.dp)
                            ) {
                                // Live active theme visualization banner
                                ActivePaletteVisualPreview(
                                    activeTitle = presetTitle,
                                    prefs = prefs,
                                    palette = palette
                                )

                                // Category filter chips (48.dp touch target)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    val filterOptions = listOf(
                                        ThemePaletteFilter.ALL to "${strings.themeFilterAll} (${DegenThemePresets.presets.size})",
                                        ThemePaletteFilter.DARK to "${strings.themeFilterDark} (${DegenThemePresets.presets.count { it.isDark }})",
                                        ThemePaletteFilter.LIGHT to "${strings.themeFilterLight} (${DegenThemePresets.presets.count { !it.isDark }})"
                                    )
                                    filterOptions.forEach { (opt, label) ->
                                        val selected = paletteFilter == opt
                                        FilterChip(
                                            selected = selected,
                                            onClick = { paletteFilter = opt },
                                            label = {
                                                Text(
                                                    text = label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                    maxLines = 1
                                                )
                                            },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = palette.accentDim,
                                                selectedLabelColor = palette.accent,
                                                containerColor = palette.bgVoid,
                                                labelColor = palette.textSecondary
                                            ),
                                            modifier = Modifier
                                                .heightIn(min = 48.dp)
                                                .testTag("theme_filter_${opt.name}")
                                        )
                                    }
                                }

                                // 2-column visual chart + UI preview grid
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    filteredPresets.chunked(2).forEach { pair ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            pair.forEach { preset ->
                                                ThemePresetVisualCard(
                                                    preset = preset,
                                                    selected = prefs.themePresetId == preset.id,
                                                    palette = palette,
                                                    onClick = { onApplyThemePreset(preset) },
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                            if (pair.size == 1) {
                                                Spacer(Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    val showAccentSwatches = matches(strings.accentColorLabel, "accent", "acento", "color", strings.settingsSecQuickColors)
                    val showBgSwatches = matches(strings.chartBgColorLabel, "background", "fondo", "color", strings.settingsSecQuickColors)
                    val showCandleSwatches = matches(strings.candleThemeLabel, strings.bullCandleColorLabel, strings.bearCandleColorLabel, "vela", "candle", "bull", "bear", strings.settingsSecQuickColors)
                    val showPositionSwatches = matches(strings.drawPosColorsLabel, strings.drawPosColorProfit, strings.drawPosColorLoss, strings.drawPosColorEntry, "long", "short", "tp", "sl", "posicion", "position", strings.settingsSecQuickColors)
                    if (showAccentSwatches || showBgSwatches || showCandleSwatches || showPositionSwatches) {
                        CollapsibleSettingsSection(
                            title = strings.settingsSecQuickColors,
                            icon = iconPack.palette,
                            expanded = isSearching || quickColorsExpanded,
                            onToggle = { quickColorsExpanded = !quickColorsExpanded },
                            sectionId = "appearance_quick_colors"
                        ) {
                            if (showAccentSwatches) {
                                renderedCount++
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(palette.card)
                                        .padding(12.dp)
                                ) {
                                    Text(strings.accentColorLabel, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                                    Spacer(Modifier.height(8.dp))
                                    ColorSwatchesWithManualPicker(
                                        swatches = DegenThemePresets.accentSwatches,
                                        selectedHex = prefs.accentColorHex,
                                        testTagPrefix = "settings_accent",
                                        swatchSize = 30.dp,
                                        onColorSelected = onSetAccentColor
                                    )
                                }
                            }
                            if (showBgSwatches) {
                                renderedCount++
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
                                    ColorSwatchesWithManualPicker(
                                        swatches = bgSwatches,
                                        selectedHex = prefs.chartBgColorHex,
                                        testTagPrefix = "settings_chart_bg",
                                        swatchTagPrefix = "chart_bg_swatch",
                                        swatchSize = 30.dp,
                                        onColorSelected = onSetChartBgColor
                                    )
                                }
                            }
                            if (showCandleSwatches) {
                                renderedCount++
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
                                    ColorSwatchesWithManualPicker(
                                        swatches = DegenThemePresets.bullCandleSwatches,
                                        selectedHex = prefs.bullCandleColorHex,
                                        testTagPrefix = "settings_bull_candle",
                                        swatchTagPrefix = "bull_color_swatch",
                                        swatchSize = 30.dp,
                                        onColorSelected = { hex -> onSetCandleColors(hex, prefs.bearCandleColorHex) }
                                    )
                                    Spacer(Modifier.height(10.dp))
                                    Text(strings.bearCandleColorLabel, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                                    Spacer(Modifier.height(5.dp))
                                    ColorSwatchesWithManualPicker(
                                        swatches = DegenThemePresets.bearCandleSwatches,
                                        selectedHex = prefs.bearCandleColorHex,
                                        testTagPrefix = "settings_bear_candle",
                                        swatchTagPrefix = "bear_color_swatch",
                                        swatchSize = 30.dp,
                                        onColorSelected = { hex -> onSetCandleColors(prefs.bullCandleColorHex, hex) }
                                    )
                                }
                            }
                            if (showPositionSwatches) {
                                renderedCount++
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("settings_position_colors_card")
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(palette.card)
                                        .padding(12.dp)
                                ) {
                                    Text(strings.drawPosColorsLabel, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                                    Spacer(Modifier.height(8.dp))
                                    PositionColorsEditor(
                                        profitColorHex = prefs.posProfitColorHex.takeIf { it > 0L },
                                        lossColorHex = prefs.posLossColorHex.takeIf { it > 0L },
                                        entryColorHex = prefs.posEntryColorHex.takeIf { it > 0L },
                                        testTagPrefix = "settings_pos_color",
                                        onColorsChanged = { p, l, e ->
                                            onSetPositionColors(p ?: 0L, l ?: 0L, e ?: 0L)
                                        }
                                    )
                                }
                            }
                        }
                    }

                    val showCustomPalette = matches(strings.paletteEditorTitle, strings.paletteEditorSub, strings.settingsSecCustomPalette, "hsl", "hex", "paleta", "palette", "custom", "rueda", "wheel")
                    if (showCustomPalette) {
                        renderedCount++
                        val savedPalettes = remember(prefs.savedCustomPalettesJson) {
                            SavedCustomPaletteCodec.decode(prefs.savedCustomPalettesJson)
                        }
                        CollapsibleSettingsSection(
                            title = strings.settingsSecCustomPalette,
                            icon = Icons.Rounded.Style,
                            expanded = isSearching || customPaletteExpanded,
                            onToggle = { customPaletteExpanded = !customPaletteExpanded },
                            sectionId = "appearance_custom_palette",
                            summaryBadge = when {
                                savedPalettes.isNotEmpty() -> "${savedPalettes.size}"
                                prefs.themePresetId == "CUSTOM" -> "Custom"
                                else -> null
                            }
                        ) {
                            CustomPaletteEditor(
                                prefs = prefs,
                                onApplyCustomPalette = onApplyCustomPalette,
                                savedPalettes = savedPalettes,
                                onSaveCustomPalette = onSaveCustomPalette,
                                onApplySavedPalette = onApplySavedPalette,
                                onDeleteSavedPalette = onDeleteSavedPalette
                            )
                        }
                    }

                    val showIconPacks = matches(strings.iconPackTitle, strings.iconPackSub, "icon", "icono", "material", "ios", "hyperos", "xiaomi", "pastel", "chic")
                    val showFontSelector = matches(strings.fontSelectorTitle, strings.fontSelectorSub, "font", "fuente", "tipografía", "inter", "nothing", "pixel", "jetbrains", "space", "outfit", "poppins", "montserrat", "roboto", "jakarta")
                    val showTextSize = matches(
                        strings.textSizeTitle,
                        strings.textSizeSub,
                        strings.appFontSizeLabel,
                        strings.chartFontSizeLabel,
                        "tamaño",
                        "letra",
                        "size",
                        "font",
                        "escala",
                        "scale",
                        "gráfico",
                        "chart",
                        "app",
                        "grande",
                        "pequeña",
                        "texto",
                        "text"
                    )
                    if (showIconPacks || showFontSelector || showTextSize) {
                        SettingsGroupCaption(
                            if (strings.language == AppLanguage.ES) "ÍCONOS Y TIPOGRAFÍA" else "ICONS & TYPOGRAPHY"
                        )
                    }
                    if (showIconPacks) {
                        renderedCount++
                        CollapsibleSettingsSection(
                            title = strings.iconPackTitle,
                            icon = iconPack.navMenuSelected,
                            expanded = isSearching || iconPackExpanded,
                            onToggle = { iconPackExpanded = !iconPackExpanded },
                            sectionId = "typography_icon_packs",
                            summaryBadge = activeIconPackLabel
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("icon_pack_selector_card")
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(palette.card)
                                    .padding(12.dp)
                            ) {
                                Text(strings.iconPackSub, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                                val styles = IconPackStyle.entries
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    styles.chunked(2).forEach { pair ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            pair.forEach { pack ->
                                                val sel = activeIconPackStyle == pack
                                                val previewPack = remember(pack) { AppIconPack.fromStyle(pack) }
                                                val label = if (strings.language == AppLanguage.ES) pack.labelEs else pack.labelEn
                                                val sub = if (strings.language == AppLanguage.ES) pack.subtitleEs else pack.subtitleEn
                                                val accentTint = pack.softTint ?: palette.accent
                                                Column(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .heightIn(min = 66.dp)
                                                        .testTag("icon_pack_option_${pack.id}")
                                                        .clip(RoundedCornerShape(pack.cornerRadius))
                                                        .background(if (sel) accentTint.copy(alpha = 0.16f) else palette.bgVoid)
                                                        .border(
                                                            width = if (sel) 1.5.dp else 1.dp,
                                                            color = if (sel) accentTint else palette.border,
                                                            shape = RoundedCornerShape(pack.cornerRadius)
                                                        )
                                                        .clickable { onSetIconPack(pack.id) }
                                                        .padding(horizontal = 10.dp, vertical = 9.dp),
                                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                                ) {
                                                    Row(
                                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        val pTint = if (sel) accentTint else palette.textPrimary
                                                        Icon(previewPack.navWatchlistSelected, contentDescription = null, tint = pTint, modifier = Modifier.size(15.dp))
                                                        Icon(previewPack.navChartSelected, contentDescription = null, tint = pTint, modifier = Modifier.size(15.dp))
                                                        Icon(previewPack.drawTool, contentDescription = null, tint = pTint, modifier = Modifier.size(15.dp))
                                                        Icon(previewPack.alerts, contentDescription = null, tint = pTint, modifier = Modifier.size(15.dp))
                                                        Icon(previewPack.settings, contentDescription = null, tint = pTint, modifier = Modifier.size(15.dp))
                                                    }
                                                    Text(
                                                        text = label,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = if (sel) accentTint else palette.textPrimary,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = sub,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = palette.textSecondary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (showFontSelector) {
                        renderedCount++
                        CollapsibleSettingsSection(
                            title = strings.fontSelectorTitle,
                            icon = iconPack.typography,
                            expanded = isSearching || fontsExpanded,
                            onToggle = { fontsExpanded = !fontsExpanded },
                            sectionId = "typography_fonts",
                            summaryBadge = activeFontOption.label
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("font_selector_card")
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(palette.card)
                                    .padding(12.dp)
                            ) {
                                Text(strings.fontSelectorSub, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    AppFontOption.entries.forEach { fontOpt ->
                                        val sel = activeFontOption == fontOpt
                                        val tagText = if (strings.language == AppLanguage.ES) fontOpt.styleTagEs else fontOpt.styleTagEn
                                        Column(
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                            modifier = Modifier
                                                .width(146.dp)
                                                .heightIn(min = 68.dp)
                                                .testTag("font_option_${fontOpt.id}")
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (sel) palette.accentDim else palette.bgVoid)
                                                .border(
                                                    width = if (sel) 1.5.dp else 1.dp,
                                                    color = if (sel) palette.accent else palette.border,
                                                    shape = RoundedCornerShape(10.dp)
                                                )
                                                .clickable { onSetFontFamily(fontOpt.id) }
                                                .padding(horizontal = 10.dp, vertical = 8.dp)
                                        ) {
                                            Text(
                                                text = fontOpt.label,
                                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = fontOpt.displayFamily),
                                                color = if (sel) palette.accent else palette.textPrimary,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "BTC $98,420",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = fontOpt.monoFamily),
                                                color = palette.bull,
                                                maxLines = 1
                                            )
                                            Text(
                                                text = tagText,
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = fontOpt.bodyFamily),
                                                color = palette.textMuted,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (showTextSize) {
                        renderedCount++
                        val appScalePct = (prefs.appFontScale * 100f).roundToInt()
                        val chartScalePct = (prefs.chartFontScale * 100f).roundToInt()
                        val textSizeBadge = if (appScalePct == 100 && chartScalePct == 100) {
                            "100%"
                        } else {
                            "${appScalePct}% · ${chartScalePct}%"
                        }
                        var appScaleDraft by remember(prefs.appFontScale) {
                            mutableFloatStateOf(prefs.appFontScale.coerceIn(0.85f, 1.45f))
                        }
                        var chartScaleDraft by remember(prefs.chartFontScale) {
                            mutableFloatStateOf(prefs.chartFontScale.coerceIn(0.85f, 1.55f))
                        }
                        val currentDensity = LocalDensity.current
                        val baseSystemFontScale = LocalBaseSystemFontScale.current
                        val appPreviewDensity = remember(currentDensity.density, baseSystemFontScale, appScaleDraft) {
                            Density(currentDensity.density, baseSystemFontScale * appScaleDraft.coerceIn(0.85f, 1.45f))
                        }
                        val chartPreviewDensity = remember(currentDensity.density, baseSystemFontScale, chartScaleDraft) {
                            Density(currentDensity.density, baseSystemFontScale * chartScaleDraft.coerceIn(0.85f, 1.55f))
                        }
                        val appDraftPct = (appScaleDraft * 100f).roundToInt()
                        val chartDraftPct = (chartScaleDraft * 100f).roundToInt()
                        val hasCustomScale = abs(prefs.appFontScale - 1.0f) > 0.01f || abs(prefs.chartFontScale - 1.0f) > 0.01f

                        CollapsibleSettingsSection(
                            title = strings.textSizeTitle,
                            icon = Icons.Rounded.FormatSize,
                            expanded = isSearching || textSizeExpanded,
                            onToggle = { textSizeExpanded = !textSizeExpanded },
                            sectionId = "typography_text_size",
                            summaryBadge = textSizeBadge
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("text_size_settings_section")
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(palette.card)
                                    .padding(12.dp)
                            ) {
                                Text(
                                    text = strings.textSizeSub,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary
                                )

                                // App text size control
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = strings.appFontSizeLabel,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = palette.textPrimary,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Surface(
                                            color = palette.accentDim,
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = "$appDraftPct%",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = activeFontOption.monoFamily),
                                                color = palette.accent,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                    Slider(
                                        value = appScaleDraft,
                                        onValueChange = { raw ->
                                            appScaleDraft = ((raw * 20f).roundToInt() / 20f).coerceIn(0.85f, 1.45f)
                                        },
                                        onValueChangeFinished = {
                                            onSetAppFontScale(appScaleDraft)
                                        },
                                        valueRange = 0.85f..1.45f,
                                        colors = SliderDefaults.colors(
                                            thumbColor = palette.accent,
                                            activeTrackColor = palette.accent,
                                            inactiveTrackColor = palette.border
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("app_font_scale_slider")
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        listOf(0.85f, 1.0f, 1.15f, 1.30f).forEach { preset ->
                                            val pct = (preset * 100f).roundToInt()
                                            val sel = abs(appScaleDraft - preset) < 0.025f
                                            FilterChip(
                                                selected = sel,
                                                onClick = {
                                                    appScaleDraft = preset
                                                    onSetAppFontScale(preset)
                                                },
                                                label = { Text("$pct%", style = MaterialTheme.typography.labelSmall) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = palette.accentDim,
                                                    selectedLabelColor = palette.accent
                                                ),
                                                modifier = Modifier.testTag("app_font_preset_$pct")
                                            )
                                        }
                                    }
                                    Surface(
                                        color = palette.bgVoid,
                                        shape = RoundedCornerShape(8.dp),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, palette.border),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        CompositionLocalProvider(LocalDensity provides appPreviewDensity) {
                                            Text(
                                                text = if (strings.language == AppLanguage.ES) {
                                                    "Vista previa · Listas, alertas y ajustes"
                                                } else {
                                                    "Preview · Watchlists, alerts & settings"
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.textPrimary,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                                            )
                                        }
                                    }
                                }

                                HorizontalDivider(color = palette.border)

                                // Chart text size control
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = strings.chartFontSizeLabel,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = palette.textPrimary,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Surface(
                                            color = palette.accentDim,
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = "$chartDraftPct%",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = activeFontOption.monoFamily),
                                                color = palette.accent,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                    Slider(
                                        value = chartScaleDraft,
                                        onValueChange = { raw ->
                                            chartScaleDraft = ((raw * 20f).roundToInt() / 20f).coerceIn(0.85f, 1.55f)
                                        },
                                        onValueChangeFinished = {
                                            onSetChartFontScale(chartScaleDraft)
                                        },
                                        valueRange = 0.85f..1.55f,
                                        colors = SliderDefaults.colors(
                                            thumbColor = palette.accent,
                                            activeTrackColor = palette.accent,
                                            inactiveTrackColor = palette.border
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("chart_font_scale_slider")
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        listOf(0.85f, 1.0f, 1.15f, 1.30f, 1.45f).forEach { preset ->
                                            val pct = (preset * 100f).roundToInt()
                                            val sel = abs(chartScaleDraft - preset) < 0.025f
                                            FilterChip(
                                                selected = sel,
                                                onClick = {
                                                    chartScaleDraft = preset
                                                    onSetChartFontScale(preset)
                                                },
                                                label = { Text("$pct%", style = MaterialTheme.typography.labelSmall) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = palette.accentDim,
                                                    selectedLabelColor = palette.accent
                                                ),
                                                modifier = Modifier.testTag("chart_font_preset_$pct")
                                            )
                                        }
                                    }
                                    Surface(
                                        color = palette.bgVoid,
                                        shape = RoundedCornerShape(8.dp),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, palette.border),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        CompositionLocalProvider(LocalDensity provides chartPreviewDensity) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "BTC 98,420.50",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = activeFontOption.monoFamily),
                                                    color = palette.bull,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "14:30  $deviceTimeZoneOffset",
                                                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = activeFontOption.monoFamily),
                                                    color = palette.textSecondary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }

                                if (hasCustomScale) {
                                    OutlinedButton(
                                        onClick = {
                                            appScaleDraft = 1.0f
                                            chartScaleDraft = 1.0f
                                            onSetAppFontScale(1.0f)
                                            onSetChartFontScale(1.0f)
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .testTag("reset_font_scales_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.RestartAlt,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(strings.fontSizeResetBtn)
                                    }
                                }
                            }
                        }
                    }
                }

                // ── TAB 3: Data (Fused Brokers & Free API Engine, Stream, AI & Cache) ──
                if (showTab(3)) {
                    val isEs = strings.language == AppLanguage.ES
                    val showBrokersHub = matches(strings.openBrokersHubTitle, strings.visibleExchangesLabel, "broker", "exchange", "api", "bitunix", "binance", "bitget", "simplefx", "libre", "free", "motor")
                    val showExchanges = matches(strings.visibleExchangesLabel, strings.visibleExchangesSub, "exchange", "broker", "bitunix", "binance", "bitget", "simplefx", "api")
                    val showPolling = matches(strings.preferPollingSetting, strings.preferPollingSubtitle, "rest", "polling", "websocket", strings.settingsSecStreamHistory)
                    val showHistory = matches(strings.historyDepthLabel, "history", "historial", "bars", "velas", strings.settingsSecStreamHistory)
                    val showGemini = matches(strings.aiSectionTitle, strings.aiApiKeyLabel, strings.settingsSecGeminiAi, "gemini", "ia", "ai", "api key", "asistente", "assistant")
                    val showCache = matches(strings.cachedBarsStats, strings.clearCacheBtn, "cache", "caché", strings.settingsSecCacheCleanup)
                    val showClearDraw = matches(strings.clearDrawingsBtn, "draw", "dibujo", strings.settingsSecCacheCleanup)

                    if (showBrokersHub || showExchanges || showPolling || showHistory || showGemini) {
                        SettingsGroupCaption(
                            if (isEs) "BROKERS, MOTOR LIBRE DE API E IA" else "BROKERS, FREE API ENGINE & AI"
                        )
                    }

                    if (showBrokersHub) {
                        renderedCount++
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 58.dp)
                                .testTag("open_brokers_hub_button")
                                .clip(RoundedCornerShape(iconPack.style.cornerRadius))
                                .background(palette.accentDim)
                                .border(1.dp, palette.accent.copy(alpha = 0.85f), RoundedCornerShape(iconPack.style.cornerRadius))
                                .clickable { onOpenBrokersHub() }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(iconPack.brokersHub, contentDescription = null, tint = palette.accent, modifier = Modifier.size(22.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isEs) "Brokers y Motor libre de API" else "Brokers & Free API Engine",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = palette.accent,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (isEs) "Gestiona claves o conecta cualquier broker" else "Manage keys or connect any custom broker",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Text(
                                text = "$configuredConnectionCount/${allProviders.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.onAccent,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(palette.accent)
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    if (showExchanges) {
                        renderedCount++
                        val visibleCount = allProviders.count {
                            ProviderCatalog.isFixedDefault(it.providerId) || it.providerId !in prefs.hiddenProviderIds
                        }
                        CollapsibleSettingsSection(
                            title = strings.visibleExchangesLabel,
                            icon = iconPack.brokersHub,
                            expanded = isSearching || connectorsExpanded,
                            onToggle = { connectorsExpanded = !connectorsExpanded },
                            sectionId = "data_connectors",
                            summaryBadge = "$visibleCount/${allProviders.size}"
                        ) {
                            Text(strings.visibleExchangesSub, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                allProviders.forEach { spec ->
                                    val isFixed = ProviderCatalog.isFixedDefault(spec.providerId)
                                    val isVisible = isFixed || spec.providerId !in prefs.hiddenProviderIds
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(palette.card)
                                            .then(
                                                if (!isFixed) {
                                                    Modifier.clickable { onSetProviderHidden(spec.providerId, isVisible) }
                                                } else Modifier
                                            )
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(
                                                text = spec.displayName,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = palette.textPrimary,
                                                fontWeight = if (isFixed) FontWeight.SemiBold else FontWeight.Normal,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (isFixed) {
                                                Text(
                                                    text = if (isEs) "FIJO" else "FIXED",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = palette.accent,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(5.dp))
                                                        .background(palette.accentDim)
                                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        if (isFixed) {
                                            Icon(
                                                imageVector = Icons.Rounded.Lock,
                                                contentDescription = if (isEs) "Predeterminado fijo" else "Fixed default",
                                                tint = palette.accent,
                                                modifier = Modifier
                                                    .padding(end = 8.dp)
                                                    .size(18.dp)
                                            )
                                        } else {
                                            Switch(
                                                checked = isVisible,
                                                onCheckedChange = null,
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

                    if (showPolling || showHistory) {
                        CollapsibleSettingsSection(
                            title = strings.settingsSecStreamHistory,
                            icon = iconPack.lineChart,
                            expanded = isSearching || streamHistoryExpanded,
                            onToggle = { streamHistoryExpanded = !streamHistoryExpanded },
                            sectionId = "data_stream_history",
                            summaryBadge = "${prefs.historyTargetBars}"
                        ) {
                            if (showPolling) {
                                renderedCount++
                                SettingsToggleRow(
                                    title = strings.preferPollingSetting,
                                    subtitle = strings.preferPollingSubtitle,
                                    checked = prefs.preferRestPolling,
                                    onCheckedChange = onSetPreferPolling
                                )
                            }
                            if (showHistory) {
                                renderedCount++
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
                                                    .heightIn(min = 48.dp)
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
                        }
                    }

                    if (showGemini) {
                        renderedCount++
                        CollapsibleSettingsSection(
                            title = strings.settingsSecGeminiAi,
                            icon = iconPack.aiSparkle,
                            expanded = isSearching || geminiAiExpanded,
                            onToggle = { geminiAiExpanded = !geminiAiExpanded },
                            sectionId = "data_gemini_ai",
                            summaryBadge = if (hasActiveGeminiKey) strings.aiStatusActive else strings.aiStatusInactive
                        ) {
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
                                    Text(
                                        text = strings.aiSectionTitle,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = palette.textPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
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
                                                imageVector = if (revealGeminiKey) iconPack.hidden else iconPack.visible,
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
                                            imageVector = iconPack.delete,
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
                    }

                    if (showCache || showClearDraw) {
                        SettingsGroupCaption(
                            if (strings.language == AppLanguage.ES) "MANTENIMIENTO" else "MAINTENANCE"
                        )
                    }

                    if (showCache || showClearDraw) {
                        CollapsibleSettingsSection(
                            title = strings.settingsSecCacheCleanup,
                            icon = iconPack.delete,
                            expanded = isSearching || cacheCleanupExpanded,
                            onToggle = { cacheCleanupExpanded = !cacheCleanupExpanded },
                            sectionId = "data_cache_cleanup",
                            summaryBadge = "$cachedCandleCount"
                        ) {
                            if (showCache) {
                                renderedCount++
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
                            if (showClearDraw) {
                                renderedCount++
                                OutlinedButton(
                                    onClick = onClearAllDrawings,
                                    modifier = Modifier.fillMaxWidth().testTag("settings_clear_drawings_button")
                                ) {
                                    Text(strings.clearDrawingsBtn, color = palette.textSecondary)
                                }
                            }
                        }
                    }
                }

                // ── TAB 4: Alerts, Telegram, Webhook, Autosave & JSON Backup ──
                if (showTab(4)) {
                    val showAlertsManagerCard = matches(strings.manageAlertsTitle, strings.navAlerts, "alerta", "alert", "reglas", "rules")
                    if (showAlertsManagerCard) {
                        renderedCount++
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 54.dp)
                                .testTag("open_alerts_manager_from_settings")
                                .clip(RoundedCornerShape(iconPack.style.cornerRadius))
                                .background(palette.surface)
                                .border(1.dp, palette.border, RoundedCornerShape(iconPack.style.cornerRadius))
                                .clickable { onOpenAlertsManager() }
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(iconPack.alerts, contentDescription = null, tint = palette.warning, modifier = Modifier.size(20.dp))
                                Text(
                                    text = strings.manageAlertsTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (activeAlertCount > 0) {
                                    Text(
                                        text = "$activeAlertCount",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.onWarning,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(palette.warning)
                                            .padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                                Icon(iconPack.nextArrow, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    SettingsGroupCaption(
                        if (strings.language == AppLanguage.ES) "CANALES DE ALERTAS" else "ALERT CHANNELS"
                    )
                    if (matches(strings.telegramSectionTitle, "telegram", "bot", "token", "chat id", "alerta", "alert", strings.settingsSectionAlertsTelegram)) {
                        renderedCount++
                        CollapsibleSettingsSection(
                            title = strings.telegramSectionTitle,
                            icon = iconPack.alerts,
                            expanded = isSearching || alertsTelegramExpanded,
                            onToggle = { alertsTelegramExpanded = !alertsTelegramExpanded },
                            sectionId = "alerts_telegram",
                            summaryBadge = if (telegramConfig.isConfigured && telegramConfig.enabled) strings.telegramStatusActive else strings.telegramStatusInactive
                        ) {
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
                    }

                    if (matches(strings.settingsSecAlertsChannels, strings.backgroundAlertsLabel, strings.alertSoundLabel, strings.alertVibrateLabel, strings.webhookUrlLabel, "background", "segundo plano", "sonido", "sound", "vibrar", "vibrate", "webhook")) {
                        renderedCount++
                        val notifSummary = buildList {
                            if (backgroundAlertsEnabled) add(strings.backgroundAlertsActiveBadge)
                            if (alertSoundEnabled) add("Audio")
                            if (alertVibrateEnabled) add("Vib")
                            if (settingsWebhookDraft.isNotBlank()) add("Hook")
                        }.joinToString(" · ").ifBlank { strings.autosaveOffLabel }
                        CollapsibleSettingsSection(
                            title = strings.settingsSecAlertsChannels,
                            icon = iconPack.alerts,
                            expanded = isSearching || alertsNotificationsExpanded,
                            onToggle = { alertsNotificationsExpanded = !alertsNotificationsExpanded },
                            sectionId = "alerts_notifications",
                            summaryBadge = notifSummary
                        ) {
                            SettingsToggleRow(
                                title = strings.backgroundAlertsLabel,
                                subtitle = strings.backgroundAlertsSub,
                                checked = backgroundAlertsEnabled,
                                onCheckedChange = onSetBackgroundAlertsEnabled,
                                modifier = Modifier.testTag("settings_background_alerts_toggle")
                            )
                            SettingsToggleRow(strings.alertSoundLabel, null, alertSoundEnabled, onSetAlertSound)
                            SettingsToggleRow(strings.alertVibrateLabel, null, alertVibrateEnabled, onSetAlertVibrate)

                            val webhookValidation = if (settingsWebhookDraft.isBlank()) {
                                com.example.data.security.UrlSecurityValidator.ValidationResult(true)
                            } else {
                                com.example.data.security.UrlSecurityValidator.validateHttpsEndpoint(settingsWebhookDraft)
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = settingsWebhookDraft,
                                    onValueChange = { next ->
                                        settingsWebhookDraft = next
                                        val trimmed = next.trim()
                                        if (trimmed.isEmpty() || com.example.data.security.UrlSecurityValidator.validateHttpsEndpoint(trimmed).isValid) {
                                            onSaveWebhook(trimmed)
                                        }
                                    },
                                    label = { Text(strings.webhookUrlLabel, style = MaterialTheme.typography.labelSmall) },
                                    isError = settingsWebhookDraft.isNotBlank() && !webhookValidation.isValid,
                                    supportingText = if (settingsWebhookDraft.isNotBlank() && !webhookValidation.isValid) {
                                        { Text(webhookValidation.errorMessage, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.labelSmall) }
                                    } else null,
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = palette.info,
                                        unfocusedBorderColor = palette.border,
                                        focusedTextColor = palette.textPrimary,
                                        unfocusedTextColor = palette.textPrimary
                                    ),
                                    modifier = Modifier.weight(1f).testTag("settings_webhook_url_input")
                                )
                                OutlinedButton(
                                    onClick = { onTestWebhook(settingsWebhookDraft) },
                                    modifier = Modifier.testTag("settings_test_webhook_button")
                                ) {
                                    Text(strings.testWebhook, style = MaterialTheme.typography.labelSmall, color = palette.accent)
                                }
                            }
                        }
                    }

                }

                // ── TAB 5: More (Language, Cloud Sync, Logs, License & Credits) ──
                if (showTab(5)) {
                    val isEs = strings.language == AppLanguage.ES
                    val showLanguage = matches(strings.languageSetting, "idioma", "language", "español", "english")
                    val showCloudSync = matches(
                        strings.cloudSyncTitle, strings.cloudSyncSub, strings.cloudSyncSignInBtn,
                        "cloud", "nube", "google", "sync", "sincroniz", "cuenta", "account", "respaldo"
                    )
                    val showLogCard = matches(strings.menuLogTile, strings.menuTerminalLogTitle, "log", "consola", "console", "diag")
                    val showLicense = matches(strings.aboutLicenseTitle, strings.aboutLicenseBody, strings.settingsSecLicense, "gpl", "license", "licencia")
                    val showCredits = matches(strings.creditsTitle, strings.creditsBody, strings.settingsSecCredits, "créditos", "creditos", "inspiración", "inspiracion", "credits", "degenview", "github")

                    if (showLanguage) {
                        SettingsGroupCaption(if (isEs) "IDIOMA Y PREFERENCIAS" else "LANGUAGE & PREFERENCES")
                        renderedCount++
                        CollapsibleSettingsSection(
                            title = strings.languageSetting,
                            icon = iconPack.typography,
                            expanded = isSearching || languageExpanded,
                            onToggle = { languageExpanded = !languageExpanded },
                            sectionId = "data_language",
                            summaryBadge = prefs.language.label
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(palette.card)
                                    .padding(10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                AppLanguage.entries.forEach { lang ->
                                    val selected = prefs.language == lang
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 48.dp)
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

                    if (showCloudSync) {
                        SettingsGroupCaption(if (isEs) "SINCRONIZACIÓN" else "SYNCHRONIZATION")
                        renderedCount++
                        val cloudBadge = when {
                            cloudSync.isSyncing -> strings.cloudSyncStatusSyncing
                            cloudSync.user != null -> strings.cloudSyncStatusConnected
                            else -> strings.cloudSyncStatusOffline
                        }
                        CollapsibleSettingsSection(
                            title = strings.cloudSyncTitle,
                            icon = if (cloudSync.user != null) iconPack.cloudDone else iconPack.cloudSync,
                            expanded = isSearching || cloudSyncExpanded,
                            onToggle = { cloudSyncExpanded = !cloudSyncExpanded },
                            sectionId = "backup_cloud_sync",
                            summaryBadge = cloudBadge
                        ) {
                            CloudSyncSettingsCard(
                                cloudSync = cloudSync,
                                saveTimeFmt = saveTimeFmt,
                                onCloudSignIn = onCloudSignIn,
                                onCloudSyncNow = onCloudSyncNow,
                                onCloudSignOut = onCloudSignOut,
                                onSetCloudAutoSync = onSetCloudAutoSync
                            )
                        }
                    }

                    val showUpdatesCard = matches(
                        "actualización", "actualizacion", "actualizaciones", "update", "updates", "versión", "version", "github", "apk"
                    )
                    if (showUpdatesCard || showLogCard || showLicense || showCredits) {
                        SettingsGroupCaption(if (isEs) "DIAGNÓSTICOS E INFORMACIÓN" else "DIAGNOSTICS & INFO")
                    }

                    if (showUpdatesCard) {
                        renderedCount++
                        val settingsUpdateState by AppUpdateController.state.collectAsStateWithLifecycle()
                        val updateSubtitle = when (val st = settingsUpdateState) {
                            is AppUpdateState.Checking -> if (isEs) "Buscando…" else "Checking…"
                            is AppUpdateState.UpToDate -> if (isEs) "Actualizada · v${st.currentVersion}" else "Up to date · v${st.currentVersion}"
                            is AppUpdateState.UpdateAvailable -> if (isEs) "Disponible v${st.release.versionName}" else "v${st.release.versionName} available"
                            is AppUpdateState.Downloading -> {
                                val pct = st.progressPercent
                                if (pct != null) "${if (isEs) "Descargando" else "Downloading"} $pct%"
                                else if (isEs) "Descargando…" else "Downloading…"
                            }
                            is AppUpdateState.ReadyToInstall -> if (isEs) "Lista para instalar v${st.release.versionName}" else "Ready to install v${st.release.versionName}"
                            is AppUpdateState.NeedsInstallPermission -> if (isEs) "Permiso requerido para instalar" else "Install permission needed"
                            is AppUpdateState.Error -> st.message
                            AppUpdateState.Idle -> "v${BuildConfig.VERSION_NAME}"
                        }
                        val hasActionableUpdate = settingsUpdateState is AppUpdateState.UpdateAvailable ||
                            settingsUpdateState is AppUpdateState.Downloading ||
                            settingsUpdateState is AppUpdateState.ReadyToInstall ||
                            settingsUpdateState is AppUpdateState.NeedsInstallPermission
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 58.dp)
                                .testTag("settings_check_updates_tile")
                                .clip(RoundedCornerShape(iconPack.style.cornerRadius))
                                .background(palette.surface)
                                .border(
                                    1.dp,
                                    if (hasActionableUpdate) palette.accent.copy(alpha = 0.7f) else palette.border,
                                    RoundedCornerShape(iconPack.style.cornerRadius)
                                )
                                .clickable {
                                    if (hasActionableUpdate) {
                                        AppUpdateController.openDialog()
                                    } else {
                                        AppUpdateController.checkForUpdates(
                                            context = settingsContext,
                                            manual = true,
                                            onUpToDate = {
                                                onNotifyMessage(
                                                    if (isEs) "Ya tienes la última versión (v${BuildConfig.VERSION_NAME})"
                                                    else "You're on the latest version (v${BuildConfig.VERSION_NAME})"
                                                )
                                            },
                                            onError = { msg -> onNotifyMessage(msg) }
                                        )
                                    }
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SystemUpdate,
                                    contentDescription = if (isEs) "Actualizaciones" else "Updates",
                                    tint = if (hasActionableUpdate) palette.accent else palette.textSecondary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isEs) "Actualizaciones de la app" else "App updates",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = palette.textPrimary,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = updateSubtitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (hasActionableUpdate) palette.accent else palette.textSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (settingsUpdateState is AppUpdateState.Checking) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = palette.accent
                                )
                            } else {
                                Text(
                                    text = if (hasActionableUpdate) {
                                        if (isEs) "Ver" else "View"
                                    } else {
                                        if (isEs) "Buscar" else "Check"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.accent,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    if (showLogCard) {
                        renderedCount++
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 58.dp)
                                .testTag("menu_log_tile")
                                .clip(RoundedCornerShape(iconPack.style.cornerRadius))
                                .background(palette.surface)
                                .border(1.dp, palette.border, RoundedCornerShape(iconPack.style.cornerRadius))
                                .clickable { onOpenLogFromMenu() }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    iconPack.terminalLog,
                                    contentDescription = strings.menuLogTile,
                                    tint = if (logBadgeCount > 0) palette.info else palette.accent,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = strings.menuTerminalLogTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (logBadgeCount > 0) {
                                    Text(
                                        text = "$logBadgeCount",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.onInfo,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(palette.info)
                                            .padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                                Icon(iconPack.nextArrow, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }

                    if (showLicense) {
                        renderedCount++
                        CollapsibleSettingsSection(
                            title = strings.settingsSecLicense,
                            icon = iconPack.info,
                            expanded = isSearching || licenseExpanded,
                            onToggle = { licenseExpanded = !licenseExpanded },
                            sectionId = "credits_license",
                            summaryBadge = "GPL-3.0"
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(palette.card)
                                    .border(1.dp, palette.border, RoundedCornerShape(10.dp))
                                    .padding(12.dp)
                            ) {
                                Text(strings.aboutLicenseTitle, style = MaterialTheme.typography.labelLarge, color = palette.accent)
                                Spacer(Modifier.height(4.dp))
                                Text(strings.aboutLicenseBody, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                            }
                        }
                    }

                    if (showCredits) {
                        renderedCount++
                        CollapsibleSettingsSection(
                            title = strings.settingsSecCredits,
                            icon = iconPack.aiSparkle,
                            expanded = isSearching || creditsExpanded,
                            onToggle = { creditsExpanded = !creditsExpanded },
                            sectionId = "credits_attribution",
                            summaryBadge = "TradeCanvas"
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_credits_card")
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(palette.card)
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
                }

                if (renderedCount == 0 && isSearching) {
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
private fun CollapsibleSettingsSection(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    expanded: Boolean,
    onToggle: () -> Unit,
    sectionId: String,
    containerTag: String = "settings_section_$sectionId",
    headerTag: String = "settings_section_${sectionId}_header",
    summaryBadge: String? = null,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    val palette = LocalDegenColors.current
    val iconPack = LocalIconPack.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(containerTag)
            .clip(RoundedCornerShape(iconPack.style.cornerRadius))
            .background(palette.surface)
            .border(1.dp, palette.border.copy(alpha = 0.75f), RoundedCornerShape(iconPack.style.cornerRadius))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .testTag(headerTag)
                .clickable { onToggle() }
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(palette.accentDim)
                ) {
                    Icon(icon, contentDescription = null, tint = palette.accent, modifier = Modifier.size(16.dp))
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.textPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (!summaryBadge.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(palette.card)
                            .border(1.dp, palette.border.copy(alpha = 0.75f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = summaryBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accent,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) iconPack.chevronUp else iconPack.chevronDown,
                    contentDescription = title,
                    tint = palette.accent
                )
            }
        }
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
                content = content
            )
        }
    }
}

@Composable
private fun SettingsGroupCaption(text: String) {
    val palette = LocalDegenColors.current
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
        color = palette.textMuted,
        modifier = Modifier.padding(start = 4.dp, top = 2.dp)
    )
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
            onCheckedChange = null,
            colors = SwitchDefaults.colors(checkedThumbColor = palette.onAccent, checkedTrackColor = palette.accent)
        )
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
                Icon(LocalIconPack.current.terminalLog, contentDescription = null, tint = palette.accent, modifier = Modifier.size(20.dp))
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
                            itemsIndexed(
                                items = pineEntries,
                                key = { index, (head, _, sev) -> "pine_log_${index}_${sev}_${head.hashCode()}" }
                            ) { _, (head, body, sev) ->
                                val col = when {
                                    sev.contains("ERR", true) -> palette.bear
                                    sev.contains("WARN", true) -> palette.warning
                                    else -> palette.info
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

private enum class ThemePaletteFilter {
    ALL,
    DARK,
    LIGHT
}

@Composable
private fun ActivePaletteVisualPreview(
    activeTitle: String,
    prefs: AppPrefs,
    palette: DegenPalette
) {
    val strings = LocalStrings.current
    val modeLabel = if (palette.isDark) strings.darkModeBtn else strings.lightModeBtn
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("active_palette_preview_card")
            .clip(RoundedCornerShape(12.dp))
            .background(palette.bgVoid)
            .border(1.dp, palette.accent.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.surface)
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "${strings.themeActivePreviewLabel}: $activeTitle",
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "BTC/USDT · 15m · $modeLabel",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                    maxLines = 1
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(palette.accent)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = "+2.48%",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.onAccent,
                    fontWeight = FontWeight.Bold
                )
            }
        }
        MiniChartPreviewCanvas(
            bgColor = palette.bgVoid,
            surfaceColor = palette.surface,
            gridColor = palette.gridLine,
            bullColor = palette.bull,
            bearColor = palette.bear,
            accentColor = palette.accent,
            showTopUiStrip = false,
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.surface.copy(alpha = 0.85f))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(
                strings.paletteRoleBg to Color(prefs.chartBgColorHex),
                "UI" to palette.surface,
                strings.paletteRoleGrid to palette.gridLine,
                strings.paletteRoleBull to palette.bull,
                strings.paletteRoleBear to palette.bear,
                strings.paletteRoleAccent to palette.accent
            ).forEach { (roleLabel, col) ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(col)
                            .border(1.dp, palette.border, CircleShape)
                    )
                    Text(
                        text = roleLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemePresetVisualCard(
    preset: ThemePresetSpec,
    selected: Boolean,
    palette: DegenPalette,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val title = if (strings.language == AppLanguage.ES) preset.labelEs else preset.labelEn
    val categoryTag = when (preset.category) {
        ThemePresetCategory.LINUX_DEV -> "Linux/Dev"
        ThemePresetCategory.MINIMAL -> "Minimal"
        ThemePresetCategory.TRADING -> "Trading"
    }
    val modeShort = if (preset.isDark) {
        if (strings.language == AppLanguage.ES) "Osc" else "Dark"
    } else {
        if (strings.language == AppLanguage.ES) "Cla" else "Light"
    }
    val cardPalette = remember(preset.id) {
        DegenPalette.fromConfig(
            isDarkMode = preset.isDark,
            accentHex = preset.accentHex,
            bgHex = preset.bgHex,
            surfaceHex = preset.surfaceHex,
            gridHex = preset.gridHex,
            bullHex = preset.bullHex,
            bearHex = preset.bearHex
        )
    }

    Column(
        modifier = modifier
            .heightIn(min = 128.dp)
            .testTag("theme_preset_${preset.id}")
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) palette.accentDim else palette.bgVoid)
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) palette.accent else palette.border,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(74.dp)
        ) {
            MiniChartPreviewCanvas(
                bgColor = cardPalette.bgVoid,
                surfaceColor = cardPalette.surface,
                gridColor = cardPalette.gridLine,
                bullColor = cardPalette.bull,
                bearColor = cardPalette.bear,
                accentColor = cardPalette.accent,
                showTopUiStrip = true,
                modifier = Modifier.fillMaxSize()
            )
            if (selected) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(5.dp)
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(palette.accent)
                ) {
                    Icon(
                        imageVector = LocalIconPack.current.check,
                        contentDescription = null,
                        tint = palette.onAccent,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = if (selected) palette.accent else palette.textPrimary,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$categoryTag · $modeShort",
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Box(Modifier.size(8.dp).clip(CircleShape).background(Color(preset.bgHex)).border(0.75.dp, palette.border, CircleShape))
                    Box(Modifier.size(8.dp).clip(CircleShape).background(Color(preset.bullHex)))
                    Box(Modifier.size(8.dp).clip(CircleShape).background(Color(preset.bearHex)))
                    Box(Modifier.size(8.dp).clip(CircleShape).background(Color(preset.accentHex)))
                }
            }
        }
    }
}

@Composable
private fun MiniChartPreviewCanvas(
    bgColor: Color,
    surfaceColor: Color,
    gridColor: Color,
    bullColor: Color,
    bearColor: Color,
    accentColor: Color,
    showTopUiStrip: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawRect(color = bgColor, topLeft = Offset.Zero, size = size)

        val chartTop = if (showTopUiStrip) h * 0.24f else 0f
        val chartH = (h - chartTop).coerceAtLeast(1f)

        if (showTopUiStrip) {
            drawRect(
                color = surfaceColor,
                topLeft = Offset.Zero,
                size = Size(w, chartTop)
            )
            drawRoundRect(
                color = accentColor,
                topLeft = Offset(8f, chartTop * 0.30f),
                size = Size((w * 0.16f).coerceAtLeast(14f), (chartTop * 0.40f).coerceAtLeast(4f)),
                cornerRadius = CornerRadius(4f, 4f)
            )
            drawRoundRect(
                color = gridColor.copy(alpha = 0.9f),
                topLeft = Offset(14f + (w * 0.16f).coerceAtLeast(14f), chartTop * 0.35f),
                size = Size((w * 0.26f).coerceAtLeast(18f), (chartTop * 0.30f).coerceAtLeast(3f)),
                cornerRadius = CornerRadius(3f, 3f)
            )
        }

        // Grid lines
        for (i in 1..2) {
            val y = chartTop + chartH * (i / 3f)
            drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
        }
        for (i in 1..3) {
            val x = w * (i / 4f)
            drawLine(gridColor, Offset(x, chartTop), Offset(x, h), strokeWidth = 1f)
        }

        // Dashed price target / accent line + right pill
        val priceLineY = chartTop + chartH * 0.36f
        drawLine(
            color = accentColor.copy(alpha = 0.72f),
            start = Offset(0f, priceLineY),
            end = Offset(w, priceLineY),
            strokeWidth = 1.4f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f), 0f)
        )

        // Realistic miniature candles + volume bars
        val sampleBars = listOf(
            Triple(0.68f, 0.54f, true),
            Triple(0.55f, 0.62f, false),
            Triple(0.61f, 0.44f, true),
            Triple(0.45f, 0.35f, true),
            Triple(0.38f, 0.49f, false),
            Triple(0.48f, 0.28f, true),
            Triple(0.30f, 0.19f, true)
        )
        val plotW = w * 0.86f
        val step = plotW / (sampleBars.size + 1)
        val bodyW = (step * 0.54f).coerceIn(4f, 11f)
        sampleBars.forEachIndexed { idx, (openF, closeF, isBull) ->
            val cx = step * (idx + 1)
            val col = if (isBull) bullColor else bearColor
            val topY = chartTop + minOf(openF, closeF) * chartH
            val botY = chartTop + maxOf(openF, closeF) * chartH
            // Volume bar
            val volH = chartH * (0.10f + ((idx * 7) % 5) * 0.025f)
            drawRect(
                color = col.copy(alpha = 0.25f),
                topLeft = Offset(cx - bodyW * 0.5f, h - volH),
                size = Size(bodyW, volH)
            )
            // Wick
            drawLine(
                color = col,
                start = Offset(cx, (topY - chartH * 0.10f).coerceAtLeast(chartTop + 2f)),
                end = Offset(cx, (botY + chartH * 0.09f).coerceAtMost(h - 2f)),
                strokeWidth = 1.6f
            )
            // Candle body
            drawRect(
                color = col,
                topLeft = Offset(cx - bodyW * 0.5f, topY),
                size = Size(bodyW, (botY - topY).coerceAtLeast(3f))
            )
        }

        // Accent price tag pill on right edge
        drawRoundRect(
            color = accentColor,
            topLeft = Offset(w - 18f, (priceLineY - 5f).coerceAtLeast(chartTop + 1f)),
            size = Size(16f, 10f),
            cornerRadius = CornerRadius(3f, 3f)
        )
    }
}

@Composable
private fun CloudSyncSettingsCard(
    cloudSync: CloudSyncUiState,
    saveTimeFmt: SimpleDateFormat,
    onCloudSignIn: () -> Unit,
    onCloudSyncNow: () -> Unit,
    onCloudSignOut: () -> Unit,
    onSetCloudAutoSync: (Boolean) -> Unit
) {
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current
    val user = cloudSync.user
    val isConnected = user != null

    val statusText = when {
        cloudSync.isSyncing -> strings.cloudSyncStatusSyncing
        isConnected -> strings.cloudSyncStatusConnected
        else -> strings.cloudSyncStatusOffline
    }
    val statusColor = when {
        cloudSync.isSyncing -> palette.info
        isConnected -> palette.bull
        else -> palette.textSecondary
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cloud_sync_card")
            .clip(RoundedCornerShape(10.dp))
            .background(palette.card)
            .border(
                1.dp,
                if (isConnected) palette.bull.copy(alpha = 0.45f) else palette.border,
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
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = if (isConnected) LocalIconPack.current.cloudDone else Icons.Rounded.CloudOff,
                    contentDescription = null,
                    tint = statusColor,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = strings.cloudSyncTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.textPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .testTag("cloud_sync_status_badge")
                    .clip(RoundedCornerShape(6.dp))
                    .background(statusColor.copy(alpha = 0.14f))
                    .border(1.dp, statusColor.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelSmall,
                    color = statusColor,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Text(
            text = strings.cloudSyncSub,
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary
        )

        if (user != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(palette.bgVoid)
                    .border(1.dp, palette.border.copy(alpha = 0.8f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp)
            ) {
                GoogleAccountAvatar(
                    photoUrl = user.photoUrl,
                    displayName = user.displayName.ifBlank { user.email },
                    size = 34.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    if (user.displayName.isNotBlank()) {
                        Text(
                            text = user.displayName,
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (user.email.isNotBlank()) {
                        Text(
                            text = user.email,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            SettingsToggleRow(
                title = strings.cloudSyncAutoLabel,
                subtitle = strings.cloudSyncAutoSub,
                checked = cloudSync.autoSyncEnabled,
                onCheckedChange = onSetCloudAutoSync,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("cloud_sync_auto_toggle")
            )

            val lastSyncText = if (cloudSync.lastSyncedAtMs > 0L) {
                saveTimeFmt.format(Date(cloudSync.lastSyncedAtMs))
            } else {
                strings.autosaveNeverLabel
            }
            Text(
                text = "${strings.cloudSyncLastSyncLabel}: $lastSyncText",
                style = MaterialTheme.typography.labelSmall,
                color = palette.textSecondary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onCloudSyncNow,
                    enabled = !cloudSync.isSyncing,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accent,
                        contentColor = palette.onAccent
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("cloud_sync_now_btn")
                ) {
                    if (cloudSync.isSyncing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = palette.onAccent
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Sync,
                            contentDescription = strings.cloudSyncNowBtn,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = strings.cloudSyncNowBtn,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                OutlinedButton(
                    onClick = onCloudSignOut,
                    enabled = !cloudSync.isSyncing && !cloudSync.isSigningIn,
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("cloud_sync_signout_btn")
                ) {
                    Text(
                        text = strings.cloudSyncSignOutBtn,
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.bear,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        } else {
            Button(
                onClick = onCloudSignIn,
                enabled = !cloudSync.isSigningIn,
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.accent,
                    contentColor = palette.onAccent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("cloud_sync_google_signin_btn")
            ) {
                if (cloudSync.isSigningIn) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = palette.onAccent
                    )
                } else {
                    Icon(
                        imageVector = Icons.Rounded.AccountCircle,
                        contentDescription = strings.cloudSyncSignInBtn,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    text = strings.cloudSyncSignInBtn,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (!cloudSync.errorMessage.isNullOrBlank()) {
            Text(
                text = cloudSync.errorMessage,
                style = MaterialTheme.typography.labelSmall,
                color = palette.bear,
                modifier = Modifier.testTag("cloud_sync_error_text")
            )
        }

        Text(
            text = strings.cloudSyncPrivacyNote,
            style = MaterialTheme.typography.labelSmall,
            color = palette.textMuted
        )
    }
}

private val googleAvatarCache = object : LruCache<String, Bitmap>(12) {}

@Composable
private fun GoogleAccountAvatar(
    photoUrl: String,
    displayName: String,
    size: Dp,
    modifier: Modifier = Modifier
) {
    val palette = LocalDegenColors.current
    val validUrl = remember(photoUrl) {
        val trimmed = photoUrl.trim()
        trimmed.takeIf {
            it.isNotEmpty() && com.example.data.security.UrlSecurityValidator.validateHttpsEndpoint(it).isValid
        }
    }
    var bitmap by remember(validUrl) {
        mutableStateOf(validUrl?.let { googleAvatarCache.get(it) })
    }

    LaunchedEffect(validUrl) {
        val startUrl = validUrl ?: return@LaunchedEffect
        if (bitmap != null) return@LaunchedEffect
        val loaded = withContext(Dispatchers.IO) {
            runCatching {
                var currentUrl: String = startUrl
                var hops = 0
                var conn: HttpURLConnection? = null
                try {
                    while (hops <= 3) {
                        val urlCheck = com.example.data.security.UrlSecurityValidator.validateHttpsEndpoint(currentUrl)
                        if (!urlCheck.isValid) return@runCatching null
                        val nextConn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
                            instanceFollowRedirects = false
                            connectTimeout = 5_000
                            readTimeout = 5_000
                            requestMethod = "GET"
                        }
                        conn = nextConn
                        val code = nextConn.responseCode
                        if (code in 300..399) {
                            val location = nextConn.getHeaderField("Location").orEmpty().trim()
                            nextConn.disconnect()
                            conn = null
                            if (location.isEmpty() || hops == 3) return@runCatching null
                            currentUrl = URL(URL(currentUrl), location).toString()
                            hops++
                            continue
                        }
                        if (code !in 200..299) return@runCatching null
                        val contentType = nextConn.contentType?.lowercase(java.util.Locale.ROOT).orEmpty()
                        if (contentType.isNotBlank() && !contentType.startsWith("image/")) {
                            return@runCatching null
                        }
                        val bytes = nextConn.inputStream.use { input ->
                            val out = java.io.ByteArrayOutputStream()
                            val buf = ByteArray(4096)
                            var total = 0
                            while (true) {
                                val n = input.read(buf)
                                if (n <= 0) break
                                total += n
                                if (total > 2 * 1024 * 1024) return@runCatching null
                                out.write(buf, 0, n)
                            }
                            out.toByteArray()
                        }
                        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                        val maxSide = maxOf(bounds.outWidth, bounds.outHeight)
                        var sampleSize = 1
                        while (maxSide / (sampleSize * 2) >= 256) {
                            sampleSize *= 2
                        }
                        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
                        return@runCatching BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
                    }
                    null
                } finally {
                    conn?.disconnect()
                }
            }.getOrNull()
        }
        if (loaded != null) {
            googleAvatarCache.put(validUrl, loaded)
            bitmap = loaded
        }
    }

    val initials = remember(displayName) {
        displayName.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(palette.accentDim)
            .border(1.dp, palette.accent.copy(alpha = 0.55f), CircleShape)
            .testTag("google_account_avatar")
    ) {
        val currentBitmap = bitmap
        if (currentBitmap != null) {
            Image(
                bitmap = currentBitmap.asImageBitmap(),
                contentDescription = displayName.ifBlank { "Google avatar" },
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else if (initials.isNotEmpty()) {
            Text(
                text = initials,
                style = MaterialTheme.typography.labelMedium,
                color = palette.accent,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.AccountCircle,
                contentDescription = displayName.ifBlank { "Google account" },
                tint = palette.accent,
                modifier = Modifier.size(size * 0.68f)
            )
        }
    }
}
