package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.PineScriptEntity
import com.example.engine.pine.BuiltInIndicatorSpec
import com.example.engine.pine.IndicatorCatalog
import com.example.engine.pine.IndicatorCategory
import com.example.i18n.AppLanguage
import com.example.i18n.LocalStrings
import com.example.ui.chart.BuiltInTemplates
import com.example.ui.chart.DrawingToolCategory
import com.example.ui.chart.DrawingToolType
import com.example.ui.chart.IndicatorTemplate
import com.example.ui.chart.TemplateJsonCodec
import com.example.ui.theme.LocalDegenColors

@Composable
fun ChartSideDrawer(
    isOpen: Boolean,
    activeTool: DrawingToolType,
    favoriteDrawingTools: Set<String>,
    favoriteIndicatorIds: Set<String>,
    pineScripts: List<PineScriptEntity>,
    onToggleOpen: () -> Unit,
    onSelectDrawingTool: (DrawingToolType) -> Unit,
    onToggleFavoriteDrawingTool: (DrawingToolType) -> Unit,
    onToggleCatalogIndicator: (BuiltInIndicatorSpec) -> Unit,
    onToggleFavoriteIndicator: (String) -> Unit,
    onOpenIndicatorSettings: (String) -> Unit,
    onToggleUserScriptActive: (PineScriptEntity) -> Unit = {},
    selectedTab: Int = 0,
    onSelectTab: (Int) -> Unit = {},
    showEdgeToggleTab: Boolean = true,
    recentDrawingTools: List<String> = emptyList(),
    customIndicatorTemplatesJson: String = "[]",
    onApplyIndicatorTemplate: (IndicatorTemplate) -> Unit = {},
    onSaveIndicatorTemplate: (String) -> Unit = {},
    onDeleteIndicatorTemplate: (String) -> Unit = {},
    onExportIndicatorTemplates: () -> String = { "[]" },
    onImportIndicatorTemplates: (String) -> Unit = {},
    onNotifyMessage: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current
    val clipboard = LocalClipboardManager.current
    val drawerWidth = 304.dp
    val slideProgress by animateFloatAsState(
        targetValue = if (isOpen) 1f else 0f,
        animationSpec = tween(durationMillis = 175, easing = FastOutSlowInEasing),
        label = "side_drawer_slide"
    )
    // Pre-cache all 70+ drawing tool icons & labels before the drawer opens so frame 0 has zero lookup lag
    val toolMetaMap = rememberDrawingToolMetaMap(strings)
    val toolsListState = rememberLazyListState()
    val indicatorListState = rememberLazyListState()

    var favOnly by remember { mutableStateOf(false) }
    var toolCategory by remember { mutableStateOf<DrawingToolCategory?>(null) }
    var toolSearch by remember { mutableStateOf("") }
    var indicatorCategoryFilter by remember { mutableStateOf("ALL") } // "ALL", "ACTIVE", or IndicatorCategory.name
    var indicatorPanelFilter by remember { mutableStateOf("ALL") } // "ALL", "OVERLAY", "SUBPANEL"
    var search by remember { mutableStateOf("") }
    val catalogIds = remember { IndicatorCatalog.allIndicators.mapTo(HashSet()) { it.id } }
    val userScripts = remember(pineScripts, catalogIds) {
        pineScripts
            .filter { !it.isBuiltIn && it.id !in catalogIds }
            .distinctBy { it.id }
    }
    val userScriptMeta = remember(userScripts) {
        userScripts.associate { script ->
            script.id to (inferPineScriptIsOverlay(script.sourceCode) to extractPineDefaultParamsPreview(script.sourceCode))
        }
    }

    if (isOpen) {
        BackHandler { onToggleOpen() }
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxHeight()
            .graphicsLayer {
                translationX = if (isOpen || slideProgress > 0.01f) {
                    -(1f - slideProgress) * drawerWidth.toPx()
                } else {
                    0f
                }
            }
    ) {
        if (isOpen || slideProgress > 0.01f) {
            Box(
                contentAlignment = Alignment.CenterEnd,
                modifier = Modifier
                    .width(drawerWidth)
                    .fillMaxHeight()
                    .clipToBounds()
            ) {
                Surface(
                    color = palette.surface.copy(alpha = 0.98f),
                    tonalElevation = 8.dp,
                    modifier = Modifier
                        .requiredWidth(drawerWidth)
                        .fillMaxHeight()
                        .graphicsLayer {
                            alpha = (slideProgress * 1.15f).coerceIn(0f, 1f)
                        }
                        .border(1.dp, palette.border)
                        .imePadding()
                        .then(
                            if (isOpen) {
                                Modifier.pointerInput(Unit) {
                                    awaitPointerEventScope {
                                        while (true) {
                                            awaitPointerEvent(PointerEventPass.Final)
                                        }
                                    }
                                }
                            } else {
                                Modifier
                            }
                        )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth()
                            .padding(10.dp)
                    ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (selectedTab == 0) strings.sideDrawerTools else strings.sideDrawerIndicators,
                            style = MaterialTheme.typography.titleSmall,
                            color = palette.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(
                            onClick = onToggleOpen,
                            modifier = Modifier.size(34.dp).testTag("close_side_drawer_button")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Close", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                        }
                    }

                    Spacer(Modifier.height(6.dp))

                    // 2 Tabs: Tools vs Indicators
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            0 to "${strings.sideDrawerTools} (${DrawingToolType.allDrawableTools.size})",
                            1 to "${strings.sideDrawerIndicators} (${IndicatorCatalog.allIndicators.size + userScripts.size})"
                        ).forEach { (idx, title) ->
                            val sel = selectedTab == idx
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("side_drawer_tab_$idx")
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (sel) palette.accentDim else palette.card)
                                    .border(1.dp, if (sel) palette.accent else palette.border, RoundedCornerShape(8.dp))
                                    .clickable { onSelectTab(idx) }
                                    .padding(vertical = 7.dp, horizontal = 4.dp)
                            ) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (sel) palette.accent else palette.textSecondary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(6.dp))

                    val activeIndicatorCount = remember(pineScripts) {
                        pineScripts.count { it.isActive }
                    }

                    // Favorites / All filter row + Active instance counter
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = !favOnly,
                            onClick = { favOnly = false },
                            label = { Text(strings.sideDrawerAll, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.accentDim,
                                selectedLabelColor = palette.accent
                            )
                        )
                        FilterChip(
                            selected = favOnly,
                            onClick = { favOnly = true },
                            leadingIcon = { Icon(Icons.Rounded.Star, contentDescription = null, modifier = Modifier.size(14.dp)) },
                            label = { Text(strings.sideDrawerFavorites, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.accentDim,
                                selectedLabelColor = palette.accent
                            )
                        )
                        if (selectedTab == 1) {
                            Spacer(Modifier.weight(1f))
                            Surface(
                                color = if (activeIndicatorCount > 0) palette.accentDim else palette.card,
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .testTag("ind_active_counter_badge")
                                    .border(
                                        1.dp,
                                        if (activeIndicatorCount > 0) palette.accent else palette.border,
                                        RoundedCornerShape(999.dp)
                                    )
                            ) {
                                Text(
                                    text = "${strings.indActiveCounterPrefix}: $activeIndicatorCount",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = if (activeIndicatorCount > 0) palette.accent else palette.textSecondary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    if (selectedTab == 1) {
                        OutlinedTextField(
                            value = search,
                            onValueChange = { search = it },
                            placeholder = { Text(strings.sideDrawerSearchInd, style = MaterialTheme.typography.bodySmall, color = palette.textMuted) },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(16.dp)) },
                            trailingIcon = if (search.isNotEmpty()) {
                                {
                                    IconButton(
                                        onClick = { search = "" },
                                        modifier = Modifier.size(28.dp).testTag("side_drawer_search_clear")
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = palette.textSecondary, modifier = Modifier.size(14.dp))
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
                                .padding(bottom = 6.dp)
                                .testTag("side_drawer_indicator_search")
                        )
                    }

                    HorizontalDivider(color = palette.border)
                    Spacer(Modifier.height(4.dp))

                    if (selectedTab == 0) {
                        OutlinedTextField(
                            value = toolSearch,
                            onValueChange = { toolSearch = it },
                            placeholder = { Text(strings.drawSearchToolsHint, style = MaterialTheme.typography.bodySmall, color = palette.textMuted) },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(16.dp)) },
                            trailingIcon = if (toolSearch.isNotEmpty()) {
                                {
                                    IconButton(
                                        onClick = { toolSearch = "" },
                                        modifier = Modifier.size(28.dp).testTag("side_drawer_tool_search_clear")
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = palette.textSecondary, modifier = Modifier.size(14.dp))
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
                                .padding(bottom = 6.dp)
                                .testTag("side_drawer_tool_search")
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(bottom = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            FilterChip(
                                selected = toolCategory == null,
                                onClick = { toolCategory = null },
                                label = { Text(strings.drawCatAll, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp)) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = palette.accentDim,
                                    selectedLabelColor = palette.accent
                                ),
                                modifier = Modifier.testTag("drawer_tool_cat_ALL")
                            )
                            val catChips = listOf(
                                DrawingToolCategory.LINES to strings.drawCatLines,
                                DrawingToolCategory.GANN_FIB to strings.drawCatGannFib,
                                DrawingToolCategory.CHANNELS_PITCHFORK to strings.drawCatChannelsPitchfork,
                                DrawingToolCategory.PATTERNS_ELLIOTT to strings.drawCatPatterns,
                                DrawingToolCategory.PROJECTION_RISK_MEASURE to strings.drawCatProjectionMeasure,
                                DrawingToolCategory.SHAPES_BRUSHES to strings.drawCatShapesBrushes,
                                DrawingToolCategory.TEXT_NOTES_STICKERS to strings.drawCatTextStickers
                            )
                            catChips.forEach { (cat, catLabel) ->
                                val sel = toolCategory == cat
                                FilterChip(
                                    selected = sel,
                                    onClick = { toolCategory = cat },
                                    label = { Text(catLabel, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp)) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = palette.accentDim,
                                        selectedLabelColor = palette.accent
                                    ),
                                    modifier = Modifier.testTag("drawer_tool_cat_${cat.name}")
                                )
                            }
                        }

                        val recentTools = remember(recentDrawingTools) {
                            recentDrawingTools
                                .mapNotNull { name -> DrawingToolType.entries.firstOrNull { it.name == name && it != DrawingToolType.NONE } }
                                .distinct()
                                .take(6)
                        }

                        val shownTools = remember(favOnly, favoriteDrawingTools, toolCategory, toolSearch, toolMetaMap) {
                            val q = toolSearch.trim()
                            val base = when (toolCategory) {
                                null -> DrawingToolType.allDrawableTools
                                DrawingToolCategory.LINES -> DrawingToolType.lineTools
                                DrawingToolCategory.GANN_FIB -> DrawingToolType.gannAndFibTools
                                DrawingToolCategory.CHANNELS_PITCHFORK -> DrawingToolType.channelAndPitchforkTools
                                DrawingToolCategory.PATTERNS_ELLIOTT -> DrawingToolType.patternAndWaveTools
                                DrawingToolCategory.PROJECTION_RISK_MEASURE -> DrawingToolType.projectionAndMeasureTools
                                DrawingToolCategory.SHAPES_BRUSHES -> DrawingToolType.shapeAndBrushTools
                                DrawingToolCategory.TEXT_NOTES_STICKERS -> DrawingToolType.textAndStickerTools
                            }
                            base.filter { tool ->
                                val matchFav = !favOnly || tool.name in favoriteDrawingTools
                                val meta = toolMetaMap.getValue(tool)
                                val matchQuery = q.isEmpty() ||
                                    meta.label.contains(q, ignoreCase = true) ||
                                    tool.searchAliases.contains(q, ignoreCase = true) ||
                                    tool.name.contains(q, ignoreCase = true)
                                matchFav && matchQuery
                            }
                        }
                        LazyColumn(
                            state = toolsListState,
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            contentPadding = PaddingValues(bottom = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (!favOnly && toolSearch.isBlank() && toolCategory == null && recentTools.isNotEmpty()) {
                                item(key = "recent_tools_strip") {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(bottom = 4.dp)
                                            .testTag("drawer_recent_tools_row"),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = strings.drawRecentsStripLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.accent,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            recentTools.forEach { rTool ->
                                                val rMeta = toolMetaMap.getValue(rTool)
                                                val isSel = activeTool == rTool
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier
                                                        .testTag("drawer_recent_tool_${rTool.name}")
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .background(if (isSel) palette.accentDim else palette.card)
                                                        .border(1.dp, if (isSel) palette.accent else palette.border, RoundedCornerShape(8.dp))
                                                        .clickable {
                                                            onSelectDrawingTool(rTool)
                                                            onToggleOpen()
                                                        }
                                                        .padding(horizontal = 8.dp, vertical = 5.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = rMeta.icon,
                                                        contentDescription = rMeta.label,
                                                        tint = if (isSel) palette.accent else palette.textPrimary,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(
                                                        text = rMeta.label,
                                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                        color = palette.textPrimary
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            items(shownTools, key = { it.name }) { tool ->
                                val meta = toolMetaMap.getValue(tool)
                                val isSel = activeTool == tool
                                val isFav = tool.name in favoriteDrawingTools
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("drawer_tool_${tool.name}")
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isSel) palette.accentDim else palette.card)
                                        .border(1.dp, if (isSel) palette.accent else palette.border, RoundedCornerShape(8.dp))
                                        .clickable {
                                            onSelectDrawingTool(tool)
                                            onToggleOpen()
                                        }
                                        .padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(meta.icon, contentDescription = meta.label, tint = if (isSel) palette.accent else palette.textPrimary, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(meta.label, style = MaterialTheme.typography.labelMedium, color = palette.textPrimary, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            text = tool.badgeLabel(strings.language == AppLanguage.ES),
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                            color = palette.textMuted
                                        )
                                    }
                                    IconButton(
                                        onClick = { onToggleFavoriteDrawingTool(tool) },
                                        modifier = Modifier.size(34.dp).testTag("fav_tool_${tool.name}")
                                    ) {
                                        Icon(
                                            imageVector = if (isFav) Icons.Rounded.Star else Icons.Outlined.StarBorder,
                                            contentDescription = "Favorite tool",
                                            tint = if (isFav) palette.accent else palette.textMuted,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        val activeMap = remember(pineScripts) {
                            pineScripts.associateBy { it.id }
                        }
                        val activeFilterSet = remember(indicatorCategoryFilter, pineScripts) {
                            if (indicatorCategoryFilter == "ACTIVE") {
                                pineScripts.filter { it.isActive }.mapTo(HashSet()) { it.id }
                            } else emptySet()
                        }
                        // Panel filters: Todos / Overlay / Subpanel
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf(
                                "ALL" to strings.indPanelAll,
                                "OVERLAY" to strings.indPanelOverlay,
                                "SUBPANEL" to strings.indPanelSubpanel
                            ).forEach { (key, label) ->
                                val sel = indicatorPanelFilter == key
                                FilterChip(
                                    selected = sel,
                                    onClick = { indicatorPanelFilter = key },
                                    label = { Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp)) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = palette.accentDim,
                                        selectedLabelColor = palette.accent
                                    ),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("ind_panel_$key")
                                )
                            }
                        }
                        // Category filters
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(bottom = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            val indChips = remember(strings.language, activeIndicatorCount) {
                                buildList {
                                    add("ALL" to strings.drawCatAll)
                                    add("ACTIVE" to "${strings.indCatActive} ($activeIndicatorCount)")
                                    IndicatorCategory.entries.forEach { cat ->
                                        val label = if (strings.language == AppLanguage.ES) cat.labelEs else cat.labelEn
                                        add(cat.name to label)
                                    }
                                }
                            }
                            indChips.forEach { (key, label) ->
                                val sel = indicatorCategoryFilter == key
                                FilterChip(
                                    selected = sel,
                                    onClick = { indicatorCategoryFilter = key },
                                    label = { Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp)) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = palette.accentDim,
                                        selectedLabelColor = palette.accent
                                    ),
                                    modifier = Modifier.testTag("ind_cat_$key")
                                )
                            }
                        }
                        val shownUserScripts = remember(userScripts, userScriptMeta, favOnly, favoriteIndicatorIds, search, indicatorCategoryFilter, indicatorPanelFilter) {
                            val q = search.trim()
                            if (indicatorCategoryFilter != "ALL" && indicatorCategoryFilter != "ACTIVE" && indicatorCategoryFilter != IndicatorCategory.MINE.name) {
                                emptyList()
                            } else {
                                userScripts.filter { s ->
                                    val (isOverlay, paramsPreview) = userScriptMeta[s.id] ?: (true to "")
                                    val matchPanel = when (indicatorPanelFilter) {
                                        "OVERLAY" -> isOverlay
                                        "SUBPANEL" -> !isOverlay
                                        else -> true
                                    }
                                    val panelKeyword = if (isOverlay) "overlay" else "subpanel"
                                    val matchQ = q.isEmpty() ||
                                        s.title.contains(q, true) ||
                                        paramsPreview.contains(q, true) ||
                                        "pine v6".contains(q, true) ||
                                        "propios".contains(q, true) ||
                                        panelKeyword.contains(q, true)
                                    (!favOnly || s.id in favoriteIndicatorIds) &&
                                        (indicatorCategoryFilter != "ACTIVE" || s.isActive) &&
                                        matchPanel &&
                                        matchQ
                                }.sortedWith(
                                    compareByDescending<PineScriptEntity> { it.id in favoriteIndicatorIds }
                                        .thenByDescending { it.isActive }
                                        .thenBy { it.title.lowercase() }
                                )
                            }
                        }
                        val shownIndicators = remember(favOnly, favoriteIndicatorIds, search, indicatorCategoryFilter, indicatorPanelFilter, activeFilterSet) {
                            val q = search.trim()
                            IndicatorCatalog.allIndicators.filter { spec ->
                                val matchFav = !favOnly || spec.id in favoriteIndicatorIds
                                val matchCat = when (indicatorCategoryFilter) {
                                    "ALL" -> true
                                    "ACTIVE" -> spec.id in activeFilterSet
                                    else -> spec.category.name == indicatorCategoryFilter
                                }
                                val matchPanel = when (indicatorPanelFilter) {
                                    "OVERLAY" -> spec.isOverlay
                                    "SUBPANEL" -> !spec.isOverlay
                                    else -> true
                                }
                                val engineKeyword = if (spec.isNative) "nativo native" else "pine v6"
                                val panelKeyword = if (spec.isOverlay) "overlay" else "subpanel"
                                val matchQ = q.isEmpty() ||
                                    spec.title.contains(q, true) ||
                                    spec.descEs.contains(q, true) ||
                                    spec.descEn.contains(q, true) ||
                                    spec.defaultParamsEs.contains(q, true) ||
                                    spec.defaultParamsEn.contains(q, true) ||
                                    engineKeyword.contains(q, true) ||
                                    panelKeyword.contains(q, true)
                                matchFav && matchCat && matchPanel && matchQ
                            }.sortedWith(
                                compareByDescending<BuiltInIndicatorSpec> { it.id in favoriteIndicatorIds }
                                    .thenByDescending { it.category == IndicatorCategory.MINE }
                                    .thenBy { it.category.ordinal }
                            )
                        }
                        val favUserScripts = remember(shownUserScripts, favoriteIndicatorIds) {
                            shownUserScripts.filter { it.id in favoriteIndicatorIds }
                        }
                        val restUserScripts = remember(shownUserScripts, favoriteIndicatorIds) {
                            shownUserScripts.filter { it.id !in favoriteIndicatorIds }
                        }
                        val favCatalogIndicators = remember(shownIndicators, favoriteIndicatorIds) {
                            shownIndicators.filter { it.id in favoriteIndicatorIds }
                        }
                        val restCatalogIndicators = remember(shownIndicators, favoriteIndicatorIds) {
                            shownIndicators.filter { it.id !in favoriteIndicatorIds }
                        }
                        val isEs = strings.language == AppLanguage.ES

                        LaunchedEffect(indicatorCategoryFilter, indicatorPanelFilter, favOnly, search) {
                            indicatorListState.scrollToItem(0)
                        }
                        LazyColumn(
                            state = indicatorListState,
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            contentPadding = PaddingValues(bottom = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (shownUserScripts.isEmpty() && shownIndicators.isEmpty()) {
                                item(key = "ind_empty") {
                                    Text(
                                        text = strings.indNoMatchesHint,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textMuted,
                                        modifier = Modifier.padding(vertical = 16.dp, horizontal = 6.dp)
                                    )
                                }
                            }
                            if (!favOnly && (favCatalogIndicators.isNotEmpty() || favUserScripts.isNotEmpty())) {
                                item(key = "ind_favorites_header") {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        modifier = Modifier.padding(top = 2.dp, bottom = 1.dp, start = 2.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Star,
                                            contentDescription = null,
                                            tint = palette.accent,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = strings.sideDrawerFavorites.uppercase(),
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            color = palette.accent,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                            items(favCatalogIndicators, key = { "fav_cat_${it.id}" }) { spec ->
                                val existing = activeMap[spec.id]
                                CatalogIndicatorCard(
                                    spec = spec,
                                    isActive = existing?.isActive == true,
                                    hasInstance = existing != null,
                                    isFav = true,
                                    isEs = isEs,
                                    onToggle = { onToggleCatalogIndicator(spec) },
                                    onToggleFav = { onToggleFavoriteIndicator(spec.id) },
                                    onConfigure = {
                                        onToggleOpen()
                                        onOpenIndicatorSettings(spec.id)
                                    }
                                )
                            }
                            items(favUserScripts, key = { "fav_user_${it.id}" }) { script ->
                                val (isOverlay, paramsPreview) = userScriptMeta[script.id] ?: (true to "")
                                UserScriptIndicatorCard(
                                    script = script,
                                    isOverlay = isOverlay,
                                    paramsPreview = paramsPreview,
                                    isFav = true,
                                    isEs = isEs,
                                    onToggle = { onToggleUserScriptActive(script) },
                                    onToggleFav = { onToggleFavoriteIndicator(script.id) },
                                    onConfigure = {
                                        onToggleOpen()
                                        onOpenIndicatorSettings(script.id)
                                    }
                                )
                            }
                            if (restUserScripts.isNotEmpty()) {
                                item(key = "user_pine_header") {
                                    Text(
                                        text = if (isEs) "MIS SCRIPTS PINE" else "MY PINE SCRIPTS",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = palette.textSecondary,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(top = 6.dp, bottom = 1.dp, start = 2.dp)
                                    )
                                }
                                items(restUserScripts, key = { "user_${it.id}" }) { script ->
                                    val (isOverlay, paramsPreview) = userScriptMeta[script.id] ?: (true to "")
                                    UserScriptIndicatorCard(
                                        script = script,
                                        isOverlay = isOverlay,
                                        paramsPreview = paramsPreview,
                                        isFav = false,
                                        isEs = isEs,
                                        onToggle = { onToggleUserScriptActive(script) },
                                        onToggleFav = { onToggleFavoriteIndicator(script.id) },
                                        onConfigure = {
                                            onToggleOpen()
                                            onOpenIndicatorSettings(script.id)
                                        }
                                    )
                                }
                            }
                            if (!favOnly && (favCatalogIndicators.isNotEmpty() || favUserScripts.isNotEmpty()) && restCatalogIndicators.isNotEmpty()) {
                                item(key = "ind_catalog_header") {
                                    Text(
                                        text = if (isEs) "CATÁLOGO" else "CATALOG",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = palette.textSecondary,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(top = 6.dp, bottom = 1.dp, start = 2.dp)
                                    )
                                }
                            }
                            items(restCatalogIndicators, key = { "cat_${it.id}" }) { spec ->
                                val existing = activeMap[spec.id]
                                CatalogIndicatorCard(
                                    spec = spec,
                                    isActive = existing?.isActive == true,
                                    hasInstance = existing != null,
                                    isFav = false,
                                    isEs = isEs,
                                    onToggle = { onToggleCatalogIndicator(spec) },
                                    onToggleFav = { onToggleFavoriteIndicator(spec.id) },
                                    onConfigure = {
                                        onToggleOpen()
                                        onOpenIndicatorSettings(spec.id)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
        }

        // Slim left-edge handle tab positioned smoothly inside Row bounds so hit-testing always matches visual bounds
        if (showEdgeToggleTab || isOpen || slideProgress > 0.01f) {
            Surface(
                color = palette.card.copy(alpha = 0.90f),
                shape = RoundedCornerShape(topEnd = 10.dp, bottomEnd = 10.dp),
                modifier = Modifier
                    .testTag("toggle_side_drawer_button")
                    .minimumInteractiveComponentSize()
                    .border(1.dp, if (isOpen) palette.accent else palette.border, RoundedCornerShape(topEnd = 10.dp, bottomEnd = 10.dp))
                    .clickable { onToggleOpen() }
            ) {
                Icon(
                    imageVector = if (isOpen) Icons.AutoMirrored.Rounded.KeyboardArrowLeft else Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Toggle Tools & Indicators Drawer",
                    tint = palette.accent,
                    modifier = Modifier.padding(horizontal = 3.dp, vertical = 14.dp).size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun CatalogIndicatorCard(
    spec: BuiltInIndicatorSpec,
    isActive: Boolean,
    hasInstance: Boolean,
    isFav: Boolean,
    isEs: Boolean,
    onToggle: () -> Unit,
    onToggleFav: () -> Unit,
    onConfigure: () -> Unit
) {
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current
    val catLabel = if (isEs) spec.category.labelEs else spec.category.labelEn
    val desc = if (isEs) spec.descEs else spec.descEn
    val engineBadge = if (spec.isNative) strings.indBadgeNative else strings.indBadgePineV6
    val panelBadge = if (spec.isOverlay) strings.indPanelOverlay else strings.indPanelSubpanel
    val isMine = spec.category == IndicatorCategory.MINE

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("drawer_indicator_${spec.id}")
            .clip(RoundedCornerShape(10.dp))
            .background(if (isActive) palette.accentDim else palette.card)
            .border(1.dp, if (isActive) palette.accent else palette.border, RoundedCornerShape(10.dp))
            .clickable(onClick = onToggle)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = spec.title,
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Text(
                    text = desc,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp),
                    color = palette.textSecondary,
                    maxLines = 2
                )
            }
            Switch(
                checked = isActive,
                onCheckedChange = null,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = palette.onAccent,
                    checkedTrackColor = palette.accent
                )
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                IndicatorMetaBadge(
                    text = catLabel,
                    bgColor = if (isMine) palette.accent.copy(alpha = 0.22f) else palette.card,
                    textColor = if (isMine) palette.accent else palette.textSecondary
                )
                IndicatorMetaBadge(
                    text = panelBadge,
                    bgColor = palette.info.copy(alpha = 0.14f),
                    textColor = palette.info,
                    tag = "ind_panel_badge_${spec.id}"
                )
                if (spec.isNative) {
                    IndicatorMetaBadge(
                        text = engineBadge,
                        bgColor = palette.bull.copy(alpha = 0.16f),
                        textColor = palette.bull,
                        tag = "ind_engine_badge_${spec.id}"
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onToggleFav,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = if (isFav) Icons.Rounded.Star else Icons.Outlined.StarBorder,
                        contentDescription = "Favorite indicator",
                        tint = if (isFav) palette.accent else palette.textMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
                if (hasInstance) {
                    IconButton(
                        onClick = onConfigure,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Configure",
                            tint = palette.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UserScriptIndicatorCard(
    script: PineScriptEntity,
    isOverlay: Boolean,
    paramsPreview: String,
    isFav: Boolean,
    isEs: Boolean,
    onToggle: () -> Unit,
    onToggleFav: () -> Unit,
    onConfigure: () -> Unit
) {
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current
    val panelLabel = if (isOverlay) strings.indPanelOverlay else strings.indPanelSubpanel

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("drawer_user_indicator_${script.id}")
            .clip(RoundedCornerShape(10.dp))
            .background(if (script.isActive) palette.accentDim else palette.card)
            .border(1.dp, if (script.isActive) palette.accent else palette.border, RoundedCornerShape(10.dp))
            .clickable(onClick = onToggle)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = script.title,
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                if (paramsPreview.isNotBlank()) {
                    Text(
                        text = paramsPreview,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = palette.textMuted,
                        maxLines = 1
                    )
                }
            }
            Switch(
                checked = script.isActive,
                onCheckedChange = null,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = palette.onAccent,
                    checkedTrackColor = palette.accent
                )
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                IndicatorMetaBadge(
                    text = if (isEs) "Propios" else "Mine",
                    bgColor = palette.accent.copy(alpha = 0.22f),
                    textColor = palette.accent
                )
                IndicatorMetaBadge(
                    text = strings.indBadgePineV6,
                    bgColor = palette.accentDim,
                    textColor = palette.accent,
                    tag = "ind_user_engine_badge_${script.id}"
                )
                IndicatorMetaBadge(
                    text = panelLabel,
                    bgColor = palette.info.copy(alpha = 0.14f),
                    textColor = palette.info
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onToggleFav,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = if (isFav) Icons.Rounded.Star else Icons.Outlined.StarBorder,
                        contentDescription = "Favorite indicator",
                        tint = if (isFav) palette.accent else palette.textMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = onConfigure,
                    modifier = Modifier.minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = "Configure",
                        tint = palette.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun IndicatorMetaBadge(
    text: String,
    bgColor: androidx.compose.ui.graphics.Color,
    textColor: androidx.compose.ui.graphics.Color,
    tag: String? = null
) {
    Surface(
        color = bgColor,
        shape = RoundedCornerShape(4.dp),
        modifier = if (tag != null) Modifier.testTag(tag) else Modifier
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = textColor,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
        )
    }
}

private val PINE_HEADER_OVERLAY_REGEX = Regex("""overlay\s*=\s*(true|false)""", RegexOption.IGNORE_CASE)
private val PINE_INPUT_PREVIEW_REGEX = Regex("""input(?:\.\w+)?\s*\(\s*([^,\n]+?)\s*(?:,\s*"([^"\n]+)")?""")

private fun inferPineScriptIsOverlay(sourceCode: String): Boolean {
    val header = sourceCode.lineSequence().firstOrNull { line ->
        val t = line.trim()
        t.startsWith("indicator(") || t.startsWith("strategy(") || t.startsWith("study(")
    } ?: return true
    val match = PINE_HEADER_OVERLAY_REGEX.find(header)
    return match?.groupValues?.get(1)?.equals("true", ignoreCase = true) ?: true
}

private fun extractPineDefaultParamsPreview(sourceCode: String): String {
    val parts = mutableListOf<String>()
    for (line in sourceCode.lineSequence()) {
        val trimmed = line.trim()
        if (!trimmed.contains("input")) continue
        val m = PINE_INPUT_PREVIEW_REGEX.find(trimmed) ?: continue
        val defVal = m.groupValues[1].trim().removePrefix("defval=").trim().removeSurrounding("\"")
        val title = m.groupValues.getOrNull(2)?.trim().orEmpty()
        if (defVal.isNotEmpty() && !defVal.startsWith("#")) {
            parts.add(if (title.isNotEmpty()) "$title: $defVal" else defVal)
        }
        if (parts.size >= 3) break
    }
    return parts.joinToString(" · ")
}
