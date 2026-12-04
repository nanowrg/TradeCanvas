package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.PineScriptEntity
import com.example.engine.pine.BuiltInIndicatorSpec
import com.example.engine.pine.IndicatorCatalog
import com.example.engine.pine.IndicatorCategory
import com.example.i18n.AppLanguage
import com.example.i18n.LocalStrings
import com.example.ui.chart.DrawingToolType
import com.example.ui.theme.InfoBlue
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
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current
    var favOnly by remember { mutableStateOf(false) }
    var toolCategory by remember { mutableIntStateOf(0) } // 0=All, 1=Lines, 2=Fib&Channel, 3=Shapes&Pos
    var indicatorCategoryFilter by remember { mutableStateOf("ALL") } // "ALL", "ACTIVE", or IndicatorCategory.name
    var search by remember { mutableStateOf("") }
    val userScripts = remember(pineScripts) { pineScripts.filter { !it.isBuiltIn } }

    if (isOpen) {
        BackHandler { onToggleOpen() }
    }

    Row(
        modifier = modifier.fillMaxHeight(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AnimatedVisibility(
            visible = isOpen,
            enter = slideInHorizontally(initialOffsetX = { -it }),
            exit = slideOutHorizontally(targetOffsetX = { -it })
        ) {
            Surface(
                color = palette.surface.copy(alpha = 0.98f),
                tonalElevation = 8.dp,
                modifier = Modifier
                    .width(284.dp)
                    .fillMaxHeight()
                    .border(1.dp, palette.border)
                    .imePadding()
            ) {
                Column(modifier = Modifier.fillMaxHeight().padding(10.dp)) {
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

                    // Favorites / All filter row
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
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(bottom = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(
                                0 to strings.drawCatAll,
                                1 to strings.drawCatLines,
                                2 to strings.drawCatFibChannel,
                                3 to strings.drawCatPatterns,
                                4 to strings.drawCatShapes,
                                5 to strings.drawCatMeasurePos
                            ).forEach { (catIdx, catLabel) ->
                                val sel = toolCategory == catIdx
                                FilterChip(
                                    selected = sel,
                                    onClick = { toolCategory = catIdx },
                                    label = { Text(catLabel, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp)) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = palette.accentDim,
                                        selectedLabelColor = palette.accent
                                    )
                                )
                            }
                        }

                        val shownTools = remember(favOnly, favoriteDrawingTools, toolCategory) {
                            val base = when (toolCategory) {
                                1 -> DrawingToolType.lineTools
                                2 -> DrawingToolType.fibAndChannelTools
                                3 -> DrawingToolType.patternAndWaveTools
                                4 -> DrawingToolType.shapeAndTextTools
                                5 -> DrawingToolType.measureAndPositionTools
                                else -> DrawingToolType.allDrawableTools
                            }
                            base.filter { !favOnly || it.name in favoriteDrawingTools }
                        }
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(shownTools, key = { it.name }) { tool ->
                                val meta = drawingToolUiMeta(tool, strings)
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
                                            text = if (tool.isSinglePoint) "1 tap" else "2 pts",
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
                        val activeIndicatorCount = remember(pineScripts) {
                            pineScripts.count { it.isActive }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(bottom = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            val indChips = buildList {
                                add("ALL" to strings.drawCatAll)
                                add("ACTIVE" to "${strings.indCatActive} ($activeIndicatorCount)")
                                IndicatorCategory.entries.forEach { cat ->
                                    val label = if (strings.language == AppLanguage.ES) cat.labelEs else cat.labelEn
                                    add(cat.name to label)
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
                        val shownUserScripts = remember(userScripts, favOnly, favoriteIndicatorIds, search, indicatorCategoryFilter) {
                            val q = search.trim()
                            if (indicatorCategoryFilter != "ALL" && indicatorCategoryFilter != "ACTIVE") {
                                emptyList()
                            } else {
                                userScripts.filter { s ->
                                    (!favOnly || s.id in favoriteIndicatorIds) &&
                                        (indicatorCategoryFilter != "ACTIVE" || s.isActive) &&
                                        (q.isEmpty() || s.title.contains(q, true))
                                }
                            }
                        }
                        val shownIndicators = remember(favOnly, favoriteIndicatorIds, search, indicatorCategoryFilter, activeMap) {
                            val q = search.trim()
                            IndicatorCatalog.allIndicators.filter { spec ->
                                val matchFav = !favOnly || spec.id in favoriteIndicatorIds
                                val matchCat = when (indicatorCategoryFilter) {
                                    "ALL" -> true
                                    "ACTIVE" -> activeMap[spec.id]?.isActive == true
                                    else -> spec.category.name == indicatorCategoryFilter
                                }
                                val matchQ = q.isEmpty() ||
                                    spec.title.contains(q, true) ||
                                    spec.descEs.contains(q, true) ||
                                    spec.descEn.contains(q, true)
                                matchFav && matchCat && matchQ
                            }
                        }
                        LazyColumn(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (shownUserScripts.isEmpty() && shownIndicators.isEmpty()) {
                                item(key = "ind_empty") {
                                    Text(
                                        text = strings.indNoMatchesHint,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textMuted,
                                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp)
                                    )
                                }
                            }
                            if (shownUserScripts.isNotEmpty()) {
                                item(key = "user_pine_header") {
                                    Text(
                                        text = strings.myPineScriptsSection,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.accent,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(vertical = 2.dp)
                                    )
                                }
                                items(shownUserScripts, key = { "user_${it.id}" }) { script ->
                                    val isFav = script.id in favoriteIndicatorIds
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("drawer_user_indicator_${script.id}")
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (script.isActive) palette.accentDim else palette.card)
                                            .border(1.dp, if (script.isActive) palette.accent else palette.border, RoundedCornerShape(8.dp))
                                            .clickable { onToggleUserScriptActive(script) }
                                            .padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(script.title, style = MaterialTheme.typography.labelMedium, color = palette.textPrimary, fontWeight = FontWeight.Bold)
                                            Text("Pine v6", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = palette.accent)
                                        }
                                        IconButton(
                                            onClick = { onToggleFavoriteIndicator(script.id) },
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isFav) Icons.Rounded.Star else Icons.Outlined.StarBorder,
                                                contentDescription = "Favorite indicator",
                                                tint = if (isFav) palette.accent else palette.textMuted,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                onToggleOpen()
                                                onOpenIndicatorSettings(script.id)
                                            },
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Icon(Icons.Rounded.Tune, contentDescription = "Configure", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
                                        }
                                        Switch(
                                            checked = script.isActive,
                                            onCheckedChange = { onToggleUserScriptActive(script) },
                                            colors = SwitchDefaults.colors(checkedThumbColor = palette.onAccent, checkedTrackColor = palette.accent)
                                        )
                                    }
                                }
                            }
                            items(shownIndicators, key = { it.id }) { spec ->
                                val existing = activeMap[spec.id]
                                val isActive = existing?.isActive == true
                                val isFav = spec.id in favoriteIndicatorIds
                                val catLabel = if (strings.language == AppLanguage.ES) spec.category.labelEs else spec.category.labelEn
                                val desc = if (strings.language == AppLanguage.ES) spec.descEs else spec.descEn

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("drawer_indicator_${spec.id}")
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isActive) palette.accentDim else palette.card)
                                        .border(1.dp, if (isActive) palette.accent else palette.border, RoundedCornerShape(8.dp))
                                        .clickable { onToggleCatalogIndicator(spec) }
                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(spec.title, style = MaterialTheme.typography.labelMedium, color = palette.textPrimary, fontWeight = FontWeight.Bold)
                                            Text(
                                                text = "$catLabel · ${if (spec.isOverlay) "Overlay" else "Panel"}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                                color = InfoBlue
                                            )
                                        }
                                        IconButton(
                                            onClick = { onToggleFavoriteIndicator(spec.id) },
                                            modifier = Modifier.size(30.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isFav) Icons.Rounded.Star else Icons.Outlined.StarBorder,
                                                contentDescription = "Favorite indicator",
                                                tint = if (isFav) palette.accent else palette.textMuted,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                        if (existing != null) {
                                            IconButton(
                                                onClick = {
                                                    onToggleOpen()
                                                    onOpenIndicatorSettings(spec.id)
                                                },
                                                modifier = Modifier.size(30.dp)
                                            ) {
                                                Icon(Icons.Rounded.Tune, contentDescription = "Configure", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                        Switch(
                                            checked = isActive,
                                            onCheckedChange = { onToggleCatalogIndicator(spec) },
                                            colors = SwitchDefaults.colors(checkedThumbColor = palette.onAccent, checkedTrackColor = palette.accent)
                                        )
                                    }
                                    Text(desc, style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp), color = palette.textSecondary, maxLines = 2)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Slim left-edge handle tab to expand/collapse the side drawer
        if (showEdgeToggleTab || isOpen) {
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
