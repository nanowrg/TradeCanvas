package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Palette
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.ChartDrawingEntity
import com.example.i18n.AppLanguage
import com.example.i18n.LocalStrings
import com.example.ui.chart.BuiltInTemplates
import com.example.ui.chart.DrawingStyleConfig
import com.example.ui.chart.DrawingTemplate
import com.example.ui.chart.DrawingToolType
import com.example.ui.chart.FibRatioPreset
import com.example.ui.chart.TemplateJsonCodec
import com.example.ui.theme.LocalDegenColors
import kotlin.math.roundToInt

@Composable
fun DrawingTemplatesDialog(
    drawing: ChartDrawingEntity,
    customTemplatesJson: String = "[]",
    onApplyStyleConfig: (DrawingStyleConfig) -> Unit,
    onApplyTemplate: (DrawingTemplate) -> Unit,
    onSaveTemplate: (name: String) -> Unit,
    onDeleteTemplate: (id: String) -> Unit,
    onDismiss: () -> Unit,
    onSaveDefaultPosColors: ((profitHex: Long, lossHex: Long, entryHex: Long) -> Unit)? = null
) {
    BackHandler { onDismiss() }
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current
    val tool = DrawingToolType.fromName(drawing.toolType)
    val isFibTool = tool == DrawingToolType.FIB_RETRACEMENT ||
        tool == DrawingToolType.FIB_EXTENSION ||
        tool == DrawingToolType.FIB_CHANNEL
    val isPositionTool = tool == DrawingToolType.LONG_POSITION || tool == DrawingToolType.SHORT_POSITION
    val isExtension = tool == DrawingToolType.FIB_EXTENSION

    var styleConfig by remember(drawing.id, drawing.styleConfigJson) {
        mutableStateOf(DrawingStyleConfig.fromJson(drawing.styleConfigJson))
    }
    var customLevelsText by remember(drawing.id, drawing.styleConfigJson) {
        mutableStateOf(FibRatioPreset.formatLevels(styleConfig.effectiveFibLevels(isExtension)))
    }
    var templateName by remember { mutableStateOf("") }

    val customTemplates = remember(customTemplatesJson) {
        TemplateJsonCodec.decodeDrawingTemplates(customTemplatesJson)
    }
    val allTemplates = remember(customTemplates) {
        BuiltInTemplates.drawingTemplates + customTemplates
    }

    fun updateStyle(next: DrawingStyleConfig) {
        styleConfig = next
        onApplyStyleConfig(next)
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.65f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) { onDismiss() }
        )

        Surface(
            color = palette.surface,
            shape = RoundedCornerShape(16.dp),
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .widthIn(max = 480.dp)
                .heightIn(max = 580.dp)
                .border(1.dp, palette.border, RoundedCornerShape(16.dp))
                .pointerInput(Unit) { detectTapGestures {} }
                .testTag("drawing_templates_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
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
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Palette, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                        Text(
                            text = strings.drawTemplatesTitle,
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.textPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .testTag("drawing_templates_list"),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item(key = "tpl_style_toggles") {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            FilterChip(
                                selected = styleConfig.extendLeft,
                                onClick = { updateStyle(styleConfig.copy(extendLeft = !styleConfig.extendLeft)) },
                                label = { Text(strings.drawStyleExtendLeftLabel, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = palette.accentDim,
                                    selectedLabelColor = palette.accent
                                ),
                                modifier = Modifier.testTag("tpl_style_ext_left")
                            )
                            FilterChip(
                                selected = styleConfig.extendRight,
                                onClick = { updateStyle(styleConfig.copy(extendRight = !styleConfig.extendRight)) },
                                label = { Text(strings.drawStyleExtendRightLabel, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = palette.accentDim,
                                    selectedLabelColor = palette.accent
                                ),
                                modifier = Modifier.testTag("tpl_style_ext_right")
                            )
                            FilterChip(
                                selected = styleConfig.showMidline,
                                onClick = { updateStyle(styleConfig.copy(showMidline = !styleConfig.showMidline)) },
                                label = { Text(strings.drawStyleMidlineLabel, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = palette.accentDim,
                                    selectedLabelColor = palette.accent
                                ),
                                modifier = Modifier.testTag("tpl_style_midline")
                            )
                            FilterChip(
                                selected = styleConfig.showLabels,
                                onClick = { updateStyle(styleConfig.copy(showLabels = !styleConfig.showLabels)) },
                                label = { Text(strings.drawStyleLabelsLabel, style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = palette.accentDim,
                                    selectedLabelColor = palette.accent
                                ),
                                modifier = Modifier.testTag("tpl_style_labels")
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
                                    updateStyle(styleConfig.copy(fillAlpha = nextAlpha))
                                },
                                label = { Text("${strings.drawStyleFillAlphaLabel} $fillPct%", style = MaterialTheme.typography.labelSmall) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = palette.accentDim,
                                    selectedLabelColor = palette.accent
                                ),
                                modifier = Modifier.testTag("tpl_style_fill_alpha")
                            )
                        }
                    }

                    if (isPositionTool) {
                        item(key = "tpl_pos_stats") {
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
                                    text = strings.drawPosStatsLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.accent,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.horizontalScroll(rememberScrollState())
                                ) {
                                    FilterChip(
                                        selected = styleConfig.isPositionRatioOnly,
                                        onClick = {
                                            updateStyle(
                                                styleConfig.copy(
                                                    showLabels = true,
                                                    showPosRatio = true,
                                                    showPosSideOutcome = false,
                                                    showPosQty = false,
                                                    showPosTargets = false
                                                )
                                            )
                                        },
                                        label = { Text(strings.drawPosStatRatioOnly, style = MaterialTheme.typography.labelSmall) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = palette.accentDim,
                                            selectedLabelColor = palette.accent
                                        ),
                                        modifier = Modifier.testTag("tpl_pos_ratio_only")
                                    )
                                    FilterChip(
                                        selected = styleConfig.showLabels && styleConfig.showPosRatio && styleConfig.showPosSideOutcome && styleConfig.showPosQty && styleConfig.showPosTargets,
                                        onClick = {
                                            updateStyle(
                                                styleConfig.copy(
                                                    showLabels = true,
                                                    showPosRatio = true,
                                                    showPosSideOutcome = true,
                                                    showPosQty = true,
                                                    showPosTargets = true
                                                )
                                            )
                                        },
                                        label = { Text(strings.drawPosStatAll, style = MaterialTheme.typography.labelSmall) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = palette.accentDim,
                                            selectedLabelColor = palette.accent
                                        ),
                                        modifier = Modifier.testTag("tpl_pos_all")
                                    )
                                    FilterChip(
                                        selected = styleConfig.showLabels && styleConfig.showPosRatio,
                                        onClick = { updateStyle(styleConfig.copy(showLabels = true, showPosRatio = !styleConfig.showPosRatio)) },
                                        label = { Text(strings.drawPosStatRatio, style = MaterialTheme.typography.labelSmall) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = palette.accentDim,
                                            selectedLabelColor = palette.accent
                                        ),
                                        modifier = Modifier.testTag("tpl_pos_stat_ratio")
                                    )
                                    FilterChip(
                                        selected = styleConfig.showLabels && styleConfig.showPosSideOutcome,
                                        onClick = { updateStyle(styleConfig.copy(showLabels = true, showPosSideOutcome = !styleConfig.showPosSideOutcome)) },
                                        label = { Text(strings.drawPosStatSide, style = MaterialTheme.typography.labelSmall) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = palette.accentDim,
                                            selectedLabelColor = palette.accent
                                        ),
                                        modifier = Modifier.testTag("tpl_pos_stat_side")
                                    )
                                    FilterChip(
                                        selected = styleConfig.showLabels && styleConfig.showPosQty,
                                        onClick = { updateStyle(styleConfig.copy(showLabels = true, showPosQty = !styleConfig.showPosQty)) },
                                        label = { Text(strings.drawPosStatQty, style = MaterialTheme.typography.labelSmall) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = palette.accentDim,
                                            selectedLabelColor = palette.accent
                                        ),
                                        modifier = Modifier.testTag("tpl_pos_stat_qty")
                                    )
                                    FilterChip(
                                        selected = styleConfig.showLabels && styleConfig.showPosTargets,
                                        onClick = { updateStyle(styleConfig.copy(showLabels = true, showPosTargets = !styleConfig.showPosTargets)) },
                                        label = { Text(strings.drawPosStatTargets, style = MaterialTheme.typography.labelSmall) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = palette.accentDim,
                                            selectedLabelColor = palette.accent
                                        ),
                                        modifier = Modifier.testTag("tpl_pos_stat_targets")
                                    )
                                }
                            }
                        }

                        item(key = "tpl_pos_colors") {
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
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.accent,
                                    fontWeight = FontWeight.Bold
                                )
                                PositionColorsEditor(
                                    profitColorHex = styleConfig.posProfitColorHex,
                                    lossColorHex = styleConfig.posLossColorHex,
                                    entryColorHex = styleConfig.posEntryColorHex,
                                    testTagPrefix = "tpl_pos_color",
                                    onColorsChanged = { p, l, e ->
                                        updateStyle(
                                            styleConfig.copy(
                                                posProfitColorHex = p,
                                                posLossColorHex = l,
                                                posEntryColorHex = e
                                            )
                                        )
                                    },
                                    onSaveAsDefault = onSaveDefaultPosColors
                                )
                            }
                        }
                    }

                    if (isFibTool) {
                        item(key = "tpl_fib_presets") {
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
                                    text = strings.drawFibPresetLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.accent,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.horizontalScroll(rememberScrollState())
                                ) {
                                    FibRatioPreset.entries.forEach { preset ->
                                        val isSel = styleConfig.customFibLevels.isEmpty() && styleConfig.fibPresetId == preset.name
                                        val pLabel = if (strings.language == AppLanguage.ES) preset.labelEs else preset.labelEn
                                        FilterChip(
                                            selected = isSel,
                                            onClick = {
                                                val next = styleConfig.copy(
                                                    fibPresetId = preset.name,
                                                    customFibLevels = emptyList()
                                                )
                                                customLevelsText = FibRatioPreset.formatLevels(next.effectiveFibLevels(isExtension))
                                                updateStyle(next)
                                            },
                                            label = { Text(pLabel, style = MaterialTheme.typography.labelSmall) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = palette.accentDim,
                                                selectedLabelColor = palette.accent
                                            ),
                                            modifier = Modifier.testTag("fib_preset_${preset.name}")
                                        )
                                    }
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    OutlinedTextField(
                                        value = customLevelsText,
                                        onValueChange = { customLevelsText = it },
                                        label = { Text(strings.drawCustomFibLabel, style = MaterialTheme.typography.labelSmall) },
                                        placeholder = { Text(strings.drawCustomFibHint, style = MaterialTheme.typography.labelSmall) },
                                        singleLine = true,
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = palette.accent,
                                            unfocusedBorderColor = palette.border,
                                            focusedTextColor = palette.textPrimary,
                                            unfocusedTextColor = palette.textPrimary
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("fib_custom_levels_input")
                                    )
                                    Button(
                                        onClick = {
                                            val parsed = FibRatioPreset.parseCustomLevels(customLevelsText)
                                            if (parsed.isNotEmpty()) {
                                                updateStyle(styleConfig.copy(customFibLevels = parsed))
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                                        modifier = Modifier.testTag("fib_custom_levels_apply_btn")
                                    ) {
                                        Icon(Icons.Rounded.Check, contentDescription = "Apply Fib levels", modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }

                    item(key = "tpl_save_current") {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            HorizontalDivider(color = palette.border)
                            Text(
                                text = strings.drawSaveTemplateTitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textSecondary,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedTextField(
                                    value = templateName,
                                    onValueChange = { templateName = it },
                                    placeholder = { Text(strings.drawTemplateNameHint, style = MaterialTheme.typography.bodySmall, color = palette.textMuted) },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = palette.accent,
                                        unfocusedBorderColor = palette.border,
                                        focusedTextColor = palette.textPrimary,
                                        unfocusedTextColor = palette.textPrimary
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("drawing_template_name_input")
                                )
                                Button(
                                    enabled = templateName.trim().isNotEmpty(),
                                    onClick = {
                                        val clean = templateName.trim()
                                        if (clean.isNotEmpty()) {
                                            onSaveTemplate(clean)
                                            templateName = ""
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                                    modifier = Modifier.testTag("drawing_template_save_btn")
                                ) {
                                    Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(strings.drawSaveTemplateBtn, maxLines = 1)
                                }
                            }
                        }
                    }

                    items(allTemplates, key = { it.id }) { tpl ->
                        val col = Color(tpl.colorHex)
                        val fibLabel = tpl.styleConfig.fibPresetId.takeIf { isFibTool }
                        val summary = buildString {
                            append(tpl.lineStyle)
                            append(" · ")
                            append("${tpl.strokeWidth.toInt()}px")
                            if (fibLabel != null) {
                                append(" · ")
                                append(fibLabel)
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("drawing_template_item_${tpl.id}")
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.card)
                                .border(1.dp, palette.border, RoundedCornerShape(10.dp))
                                .clickable {
                                    styleConfig = tpl.styleConfig
                                    customLevelsText = FibRatioPreset.formatLevels(tpl.styleConfig.effectiveFibLevels(isExtension))
                                    onApplyTemplate(tpl)
                                }
                                .padding(horizontal = 10.dp, vertical = 9.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(col)
                                    .border(1.dp, palette.textPrimary.copy(alpha = 0.4f), CircleShape)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tpl.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = summary,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = palette.textSecondary,
                                    maxLines = 1
                                )
                            }
                            if (!tpl.isBuiltIn) {
                                IconButton(
                                    onClick = { onDeleteTemplate(tpl.id) },
                                    modifier = Modifier
                                        .size(30.dp)
                                        .testTag("drawing_template_delete_${tpl.id}")
                                ) {
                                    Icon(
                                        Icons.Rounded.Delete,
                                        contentDescription = "Delete template",
                                        tint = palette.bear,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.End,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("drawing_templates_close_btn")
                    ) {
                        Text(
                            text = if (strings.language == AppLanguage.ES) "Listo" else "Done",
                            color = palette.accent,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
