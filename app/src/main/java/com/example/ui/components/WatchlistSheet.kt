package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.CustomProviderEntity
import com.example.data.local.WatchlistEntity
import com.example.data.local.WatchlistGroupEntity
import com.example.data.local.WatchlistGroupItemEntity
import com.example.data.network.MarketTickerQuote
import com.example.data.network.ProviderCatalog
import com.example.data.network.SymbolCatalogService
import com.example.engine.pine.PineTechnicalLib
import com.example.i18n.LocalStrings
import com.example.model.AssetClass
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.LocalDegenColors
import com.example.ui.theme.LocalIconPack
import java.util.Locale

private data class ResolvedWatchlistRow(
    val groupItem: WatchlistGroupItemEntity,
    val meta: WatchlistEntity?,
    val displayName: String,
    val description: String,
    val shortName: String,
    val assetClass: AssetClass,
    val minTick: Double
)

private val FLAG_COLOR_PALETTE = listOf(
    0xFFEF4444L, // Red
    0xFF3B82F6L, // Blue
    0xFF22C55EL, // Green
    0xFFF97316L, // Orange
    0xFFA855F7L, // Purple
    0xFFEC4899L  // Pink
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun WatchlistSheet(
    watchlist: List<WatchlistEntity>,
    watchlistGroups: List<WatchlistGroupEntity>,
    watchlistGroupItems: List<WatchlistGroupItemEntity>,
    activeGroupId: String,
    customProviders: List<CustomProviderEntity>,
    tickerQuotes: Map<String, MarketTickerQuote> = emptyMap(),
    isLoadingTickers: Boolean = false,
    activeProviderId: String,
    activeSymbol: String,
    onSelectGroup: (String) -> Unit,
    onCreateGroup: (name: String, colorHex: Long) -> Unit,
    onRenameGroup: (groupId: String, newName: String) -> Unit,
    onUpdateGroupColor: (groupId: String, colorHex: Long) -> Unit,
    onDeleteGroup: (groupId: String) -> Unit,
    onMoveItem: (groupId: String, exchange: String, symbol: String, delta: Int) -> Unit,
    onRemoveFromGroup: (groupId: String, exchange: String, symbol: String) -> Unit,
    onSelectMarket: (providerId: String, symbol: String) -> Unit,
    onRefreshTickers: () -> Unit = {},
    onOpenSymbolSearch: () -> Unit = {},
    onDismiss: () -> Unit,
    embeddedMode: Boolean = false,
    showDescriptions: Boolean = true,
    showLogos: Boolean = true,
    showFlags: Boolean = true,
    compactChange: Boolean = true,
    collapsedSections: Set<String> = emptySet(),
    onToggleShowDescriptions: (Boolean) -> Unit = {},
    onToggleShowLogos: (Boolean) -> Unit = {},
    onToggleShowFlags: (Boolean) -> Unit = {},
    onToggleCompactChange: (Boolean) -> Unit = {},
    onToggleSectionCollapsed: (groupId: String, sectionName: String) -> Unit = { _, _ -> },
    onUpdateItemSection: (groupId: String, exchange: String, symbol: String, sectionName: String) -> Unit = { _, _, _, _ -> },
    onRenameSection: (groupId: String, oldSection: String, newSection: String) -> Unit = { _, _, _ -> },
    onUpdateItemFlag: (groupId: String, exchange: String, symbol: String, flagColorHex: Long) -> Unit = { _, _, _, _ -> }
) {
    BackHandler { onDismiss() }
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current
    val iconPack = LocalIconPack.current

    var query by remember { mutableStateOf("") }
    var searchBarExpanded by remember { mutableStateOf(false) }
    var reorderMode by remember { mutableStateOf(false) }
    var viewMenuOpen by remember { mutableStateOf(false) }
    var listsPickerOpen by remember { mutableStateOf(false) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingGroup by remember { mutableStateOf<WatchlistGroupEntity?>(null) }
    var flagPickerTarget by remember { mutableStateOf<ResolvedWatchlistRow?>(null) }
    var sectionEditorTarget by remember { mutableStateOf<ResolvedWatchlistRow?>(null) }
    var renamingSectionName by remember { mutableStateOf<String?>(null) }
    var rowActionTarget by remember { mutableStateOf<ResolvedWatchlistRow?>(null) }

    val resolvedGroupId = remember(watchlistGroups, activeGroupId) {
        if (watchlistGroups.any { it.id == activeGroupId }) activeGroupId
        else watchlistGroups.firstOrNull()?.id.orEmpty()
    }
    val selectedGroup = remember(watchlistGroups, resolvedGroupId) {
        watchlistGroups.firstOrNull { it.id == resolvedGroupId }
    }

    val metaByKey = remember(watchlist) {
        watchlist.associateBy { "${it.exchange}_${it.symbol.uppercase(Locale.US)}" }
    }

    val activeRows = remember(watchlistGroupItems, resolvedGroupId, metaByKey, customProviders, query) {
        val raw = watchlistGroupItems
            .filter { it.groupId == resolvedGroupId }
            .sortedBy { it.sortOrder }
        val q = query.trim().lowercase(Locale.US)
        raw.map { gi ->
            val meta = metaByKey["${gi.exchange}_${gi.symbol.uppercase(Locale.US)}"]
            val resolvedAsset = runCatching {
                AssetClass.valueOf(meta?.assetClass ?: AssetClass.CRYPTO.name)
            }.getOrDefault(AssetClass.CRYPTO)
            val disp = meta?.displayName ?: when {
                gi.symbol.endsWith("USDT") -> "${gi.symbol.removeSuffix("USDT")}/USDT"
                else -> gi.symbol
            }
            val desc = meta?.description ?: ProviderCatalog.shortNameFor(gi.exchange, customProviders)
            val short = ProviderCatalog.shortNameFor(gi.exchange, customProviders)
            val tick = meta?.minTick ?: 0.01
            ResolvedWatchlistRow(
                groupItem = gi,
                meta = meta,
                displayName = disp,
                description = desc,
                shortName = short,
                assetClass = resolvedAsset,
                minTick = tick
            )
        }.filter { row ->
            q.isEmpty() ||
                row.groupItem.symbol.lowercase(Locale.US).contains(q) ||
                row.displayName.lowercase(Locale.US).contains(q) ||
                row.description.lowercase(Locale.US).contains(q) ||
                row.shortName.lowercase(Locale.US).contains(q) ||
                row.groupItem.sectionName.lowercase(Locale.US).contains(q)
        }
    }

    val existingSections = remember(watchlistGroupItems, resolvedGroupId) {
        watchlistGroupItems
            .filter { it.groupId == resolvedGroupId }
            .map { it.sectionName.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
    }

    val groupedSections = remember(activeRows) {
        val map = LinkedHashMap<String, MutableList<ResolvedWatchlistRow>>()
        activeRows.forEach { row ->
            val sec = row.groupItem.sectionName.trim()
            map.getOrPut(sec) { mutableListOf() }.add(row)
        }
        map.entries.map { it.key to it.value.toList() }
    }

    val containerBg = if (embeddedMode) palette.bgVoid else palette.surface
    val cardCorner = iconPack.style.cornerRadius

    val containerContent: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(containerBg)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 6.dp)
            ) {
                // Top Header Bar: [•••]   [List Name]   [Search] [Refresh] [×]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box {
                        IconButton(
                            onClick = { viewMenuOpen = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("watchlist_view_settings_button")
                        ) {
                            Icon(
                                imageVector = iconPack.moreTools,
                                contentDescription = strings.settingsTabChart,
                                tint = palette.textPrimary,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = viewMenuOpen,
                            onDismissRequest = { viewMenuOpen = false },
                            modifier = Modifier.background(palette.surface)
                        ) {
                            ViewToggleMenuItem(
                                label = strings.watchlistMenuDescriptions,
                                checked = showDescriptions,
                                checkIcon = iconPack.check,
                                onClick = { onToggleShowDescriptions(!showDescriptions) }
                            )
                            ViewToggleMenuItem(
                                label = strings.watchlistMenuLogos,
                                checked = showLogos,
                                checkIcon = iconPack.check,
                                onClick = { onToggleShowLogos(!showLogos) }
                            )
                            ViewToggleMenuItem(
                                label = strings.watchlistMenuFlags,
                                checked = showFlags,
                                checkIcon = iconPack.check,
                                onClick = { onToggleShowFlags(!showFlags) }
                            )
                            ViewToggleMenuItem(
                                label = strings.watchlistMenuCompactChange,
                                checked = compactChange,
                                checkIcon = iconPack.check,
                                onClick = { onToggleCompactChange(!compactChange) }
                            )
                            HorizontalDivider(color = palette.border.copy(alpha = 0.5f))
                            ViewToggleMenuItem(
                                label = strings.watchlistMenuReorder,
                                checked = reorderMode,
                                checkIcon = iconPack.check,
                                onClick = {
                                    reorderMode = !reorderMode
                                    viewMenuOpen = false
                                }
                            )
                            selectedGroup?.let { grp ->
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Icon(
                                            imageVector = iconPack.edit,
                                            contentDescription = null,
                                            tint = palette.textSecondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    },
                                    text = {
                                        Text(strings.editWatchlistTitle, color = palette.textPrimary)
                                    },
                                    onClick = {
                                        viewMenuOpen = false
                                        editingGroup = grp
                                    }
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(cardCorner))
                            .clickable { listsPickerOpen = true }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(Color(selectedGroup?.colorHex ?: 0xFF22C55EL))
                        )
                        Text(
                            text = selectedGroup?.name ?: strings.marketsTabLists,
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (isLoadingTickers) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(12.dp),
                                strokeWidth = 1.6.dp,
                                color = palette.accent
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                searchBarExpanded = !searchBarExpanded
                                if (!searchBarExpanded) query = ""
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("watchlist_toggle_search_button")
                        ) {
                            Icon(
                                imageVector = iconPack.search,
                                contentDescription = strings.searchSymbolHint,
                                tint = if (searchBarExpanded || query.isNotBlank()) palette.accent else palette.textPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = onRefreshTickers,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("refresh_watchlist_tickers_btn")
                        ) {
                            Icon(
                                imageVector = iconPack.refresh,
                                contentDescription = strings.searchRefreshLabel,
                                tint = palette.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("close_watchlist_button")
                        ) {
                            Icon(
                                imageVector = iconPack.close,
                                contentDescription = "Close",
                                tint = palette.textSecondary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }

                // Second Row: [≡] [Selected Pill] [Other List] [+ Añadir lista]
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box {
                        IconButton(
                            onClick = { listsPickerOpen = true },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(34.dp)
                                .testTag("watchlist_lists_menu_button")
                        ) {
                            Icon(
                                imageVector = iconPack.menuList,
                                contentDescription = strings.marketsTabLists,
                                tint = palette.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = listsPickerOpen,
                            onDismissRequest = { listsPickerOpen = false },
                            modifier = Modifier.background(palette.surface)
                        ) {
                            watchlistGroups.forEach { grp ->
                                val isSel = grp.id == resolvedGroupId
                                val count = watchlistGroupItems.count { it.groupId == grp.id }
                                DropdownMenuItem(
                                    leadingIcon = {
                                        Box(
                                            modifier = Modifier
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(Color(grp.colorHex))
                                        )
                                    },
                                    text = {
                                        Text(
                                            text = "${grp.name} ($count)",
                                            color = if (isSel) palette.accent else palette.textPrimary,
                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium
                                        )
                                    },
                                    trailingIcon = {
                                        IconButton(
                                            onClick = {
                                                listsPickerOpen = false
                                                editingGroup = grp
                                            },
                                            modifier = Modifier.minimumInteractiveComponentSize().size(30.dp)
                                        ) {
                                            Icon(
                                                imageVector = iconPack.edit,
                                                contentDescription = strings.editWatchlistTitle,
                                                tint = palette.textMuted,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    },
                                    onClick = {
                                        onSelectGroup(grp.id)
                                        listsPickerOpen = false
                                    }
                                )
                            }
                            HorizontalDivider(color = palette.border.copy(alpha = 0.5f))
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(
                                        imageVector = iconPack.add,
                                        contentDescription = null,
                                        tint = palette.accent,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                text = {
                                    Text(strings.newWatchlistBtn, color = palette.accent, fontWeight = FontWeight.Bold)
                                },
                                onClick = {
                                    listsPickerOpen = false
                                    showCreateDialog = true
                                }
                            )
                        }
                    }

                    watchlistGroups.forEach { grp ->
                        val isSelected = grp.id == resolvedGroupId
                        val grpColor = Color(grp.colorHex)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .testTag("watchlist_group_tab_${grp.id}")
                                .minimumInteractiveComponentSize()
                                .heightIn(min = 34.dp)
                                .clip(RoundedCornerShape(cardCorner))
                                .background(if (isSelected) palette.card else Color.Transparent)
                                .border(
                                    1.dp,
                                    if (isSelected) palette.border else Color.Transparent,
                                    RoundedCornerShape(cardCorner)
                                )
                                .combinedClickable(
                                    onClick = { onSelectGroup(grp.id) },
                                    onLongClick = { editingGroup = grp }
                                )
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(RoundedCornerShape(2.dp))
                                    .background(grpColor)
                            )
                            Text(
                                text = grp.name,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isSelected) palette.textPrimary else palette.textSecondary,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier
                            .testTag("new_watchlist_group_button")
                            .minimumInteractiveComponentSize()
                            .heightIn(min = 34.dp)
                            .clip(RoundedCornerShape(cardCorner))
                            .background(palette.card.copy(alpha = 0.72f))
                            .border(1.dp, palette.border.copy(alpha = 0.75f), RoundedCornerShape(cardCorner))
                            .clickable { showCreateDialog = true }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = iconPack.add,
                            contentDescription = strings.newWatchlistBtn,
                            tint = palette.textPrimary,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = strings.newWatchlistBtn,
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }

                if (searchBarExpanded) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        placeholder = {
                            Text(
                                strings.searchSymbolHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textMuted
                            )
                        },
                        leadingIcon = {
                            Icon(iconPack.search, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                        },
                        trailingIcon = {
                            IconButton(onClick = {
                                if (query.isNotEmpty()) query = "" else searchBarExpanded = false
                            }) {
                                Icon(iconPack.close, contentDescription = "Clear", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
                            }
                        },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.accent,
                            unfocusedBorderColor = palette.border,
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                            .testTag("watchlist_search_input")
                    )
                }

                HorizontalDivider(color = palette.border.copy(alpha = 0.45f))

                if (activeRows.isEmpty()) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .padding(vertical = 36.dp, horizontal = 24.dp)
                            .testTag("watchlist_empty_state")
                    ) {
                        Text(
                            text = strings.emptyWatchlistGroupHint,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary
                        )
                        Button(
                            onClick = onOpenSymbolSearch,
                            colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                            shape = RoundedCornerShape(24.dp)
                        ) {
                            Icon(iconPack.add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.watchlistAddSymbolPill, fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 78.dp),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .testTag("watchlist_group_items_list")
                    ) {
                        groupedSections.forEach { (sectionName, sectionRows) ->
                            val collapseKey = "$resolvedGroupId::$sectionName"
                            val isCollapsed = sectionName.isNotBlank() && collapseKey in collapsedSections

                            if (sectionName.isNotBlank()) {
                                item(key = "section_header_$sectionName") {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("watchlist_section_$sectionName")
                                            .combinedClickable(
                                                onClick = { onToggleSectionCollapsed(resolvedGroupId, sectionName) },
                                                onLongClick = { renamingSectionName = sectionName }
                                            )
                                            .padding(horizontal = 12.dp, vertical = 9.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (isCollapsed) iconPack.nextArrow else iconPack.chevronDown,
                                            contentDescription = sectionName,
                                            tint = palette.textSecondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = sectionName.uppercase(Locale.US),
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                letterSpacing = 0.7.sp,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = palette.textSecondary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Text(
                                            text = "${sectionRows.size}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = palette.textMuted
                                        )
                                    }
                                    HorizontalDivider(color = palette.border.copy(alpha = 0.25f))
                                }
                            }

                            if (!isCollapsed) {
                                itemsIndexed(
                                    items = sectionRows,
                                    key = { _, row -> "row_${row.groupItem.groupId}_${row.groupItem.exchange}_${row.groupItem.symbol}" }
                                ) { indexInSection, row ->
                                    val item = row.groupItem
                                    val isSelected = item.exchange == activeProviderId &&
                                        item.symbol.equals(activeSymbol, ignoreCase = true)
                                    val quote = tickerQuotes[SymbolCatalogService.tickerKey(item.exchange, item.symbol)]
                                    val isPos = (quote?.change24hPct ?: 0.0) >= 0.0
                                    val chgColor = if (isPos) palette.bull else palette.bear
                                    val chgPillTextColor = if (chgColor.luminance() > 0.45f) Color(0xFF0A0D12) else Color.White
                                    val sign = if (isPos) "+" else ""
                                    val flagColor = item.flagColorHex.takeIf { it != 0L }?.let { Color(it) }

                                    val dismissState = rememberSwipeToDismissBoxState(
                                        confirmValueChange = { value ->
                                            if (value == SwipeToDismissBoxValue.EndToStart || value == SwipeToDismissBoxValue.StartToEnd) {
                                                onRemoveFromGroup(item.groupId, item.exchange, item.symbol)
                                                true
                                            } else {
                                                false
                                            }
                                        }
                                    )

                                    SwipeToDismissBox(
                                        state = dismissState,
                                        backgroundContent = {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(palette.bear.copy(alpha = 0.22f))
                                                    .padding(horizontal = 16.dp),
                                                contentAlignment = Alignment.CenterEnd
                                            ) {
                                                Icon(
                                                    imageVector = iconPack.delete,
                                                    contentDescription = strings.deleteSymbol,
                                                    tint = palette.bear
                                                )
                                            }
                                        }
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(if (isSelected) palette.accentDim.copy(alpha = 0.35f) else containerBg)
                                                .testTag("watchlist_group_row_${item.exchange}_${item.symbol}")
                                                .combinedClickable(
                                                    onClick = {
                                                        onSelectMarket(item.exchange, item.symbol)
                                                        onDismiss()
                                                    },
                                                    onLongClick = { rowActionTarget = row }
                                                )
                                                .padding(top = 9.dp, bottom = 9.dp, end = 12.dp)
                                        ) {
                                            // Left-edge colored flag ribbon (TradingView style)
                                            if (showFlags) {
                                                Box(
                                                    contentAlignment = Alignment.CenterStart,
                                                    modifier = Modifier
                                                        .minimumInteractiveComponentSize()
                                                        .width(14.dp)
                                                        .height(34.dp)
                                                        .testTag("watchlist_flag_btn_${item.exchange}_${item.symbol}")
                                                        .clickable { flagPickerTarget = row }
                                                ) {
                                                    if (flagColor != null) {
                                                        Box(
                                                            modifier = Modifier
                                                                .width(5.dp)
                                                                .height(18.dp)
                                                                .clip(RoundedCornerShape(topEnd = 3.dp, bottomEnd = 3.dp))
                                                                .background(flagColor)
                                                        )
                                                    } else {
                                                        Box(
                                                            modifier = Modifier
                                                                .width(3.dp)
                                                                .height(10.dp)
                                                                .clip(RoundedCornerShape(topEnd = 2.dp, bottomEnd = 2.dp))
                                                                .background(palette.border.copy(alpha = 0.45f))
                                                        )
                                                    }
                                                }
                                            } else {
                                                Spacer(Modifier.width(12.dp))
                                            }

                                            if (showLogos) {
                                                SymbolMonogramBadge(
                                                    symbol = item.symbol,
                                                    assetClass = row.assetClass,
                                                    accentFallback = palette.accent
                                                )
                                                Spacer(Modifier.width(10.dp))
                                            }

                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Text(
                                                        text = row.displayName,
                                                        style = MaterialTheme.typography.titleSmall.copy(
                                                            fontSize = 14.sp,
                                                            fontWeight = FontWeight.Bold
                                                        ),
                                                        color = if (isSelected) palette.accent else palette.textPrimary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    if (sectionName.isBlank()) {
                                                        Text(
                                                            text = row.shortName,
                                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                                            color = palette.textSecondary,
                                                            modifier = Modifier
                                                                .clip(RoundedCornerShape(4.dp))
                                                                .background(palette.card)
                                                                .padding(horizontal = 4.dp, vertical = 1.dp)
                                                        )
                                                    }
                                                }
                                                if (showDescriptions && row.description.isNotBlank()) {
                                                    Text(
                                                        text = row.description,
                                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                                        color = palette.textMuted,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }

                                            Spacer(Modifier.width(8.dp))

                                            if (quote != null) {
                                                if (compactChange) {
                                                    Column(horizontalAlignment = Alignment.End) {
                                                        Text(
                                                            text = PineTechnicalLib.formatPrice(quote.lastPrice, row.minTick),
                                                            style = MaterialTheme.typography.labelLarge.copy(
                                                                fontFamily = JetBrainsMonoFamily,
                                                                fontSize = 13.5.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                fontFeatureSettings = "tnum"
                                                            ),
                                                            color = palette.textPrimary,
                                                            maxLines = 1
                                                        )
                                                        Text(
                                                            text = "${formatNetPriceChange(quote, row.minTick)}  $sign${"%.2f".format(Locale.US, quote.change24hPct)}%",
                                                            style = MaterialTheme.typography.labelSmall.copy(
                                                                fontFamily = JetBrainsMonoFamily,
                                                                fontSize = 11.sp,
                                                                fontFeatureSettings = "tnum"
                                                            ),
                                                            color = chgColor,
                                                            maxLines = 1
                                                        )
                                                    }
                                                } else {
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        Column(horizontalAlignment = Alignment.End) {
                                                            Text(
                                                                text = PineTechnicalLib.formatPrice(quote.lastPrice, row.minTick),
                                                                style = MaterialTheme.typography.labelLarge.copy(
                                                                    fontFamily = JetBrainsMonoFamily,
                                                                    fontSize = 13.sp,
                                                                    fontWeight = FontWeight.Bold,
                                                                    fontFeatureSettings = "tnum"
                                                                ),
                                                                color = palette.textPrimary,
                                                                maxLines = 1
                                                            )
                                                            Text(
                                                                text = formatNetPriceChange(quote, row.minTick),
                                                                style = MaterialTheme.typography.labelSmall.copy(
                                                                    fontFamily = JetBrainsMonoFamily,
                                                                    fontSize = 10.sp,
                                                                    fontFeatureSettings = "tnum"
                                                                ),
                                                                color = chgColor,
                                                                maxLines = 1
                                                            )
                                                        }
                                                        Box(
                                                            contentAlignment = Alignment.Center,
                                                            modifier = Modifier
                                                                .widthIn(min = 66.dp)
                                                                .clip(RoundedCornerShape(6.dp))
                                                                .background(chgColor)
                                                                .padding(horizontal = 7.dp, vertical = 5.dp)
                                                        ) {
                                                            Text(
                                                                text = "$sign${"%.2f".format(Locale.US, quote.change24hPct)}%",
                                                                style = MaterialTheme.typography.labelSmall.copy(
                                                                    fontFamily = JetBrainsMonoFamily,
                                                                    fontSize = 10.5.sp,
                                                                    fontWeight = FontWeight.Bold,
                                                                    fontFeatureSettings = "tnum"
                                                                ),
                                                                color = chgPillTextColor,
                                                                maxLines = 1
                                                            )
                                                        }
                                                    }
                                                }
                                            } else {
                                                Text(
                                                    text = "—",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = palette.textMuted
                                                )
                                            }

                                            if (reorderMode && query.isBlank() && activeRows.size > 1) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    IconButton(
                                                        onClick = { onMoveItem(item.groupId, item.exchange, item.symbol, -1) },
                                                        modifier = Modifier
                                                            .minimumInteractiveComponentSize()
                                                            .size(30.dp)
                                                            .testTag("move_up_${item.exchange}_${item.symbol}")
                                                    ) {
                                                        Icon(
                                                            imageVector = iconPack.moveUp,
                                                            contentDescription = strings.watchlistMoveUpDesc,
                                                            tint = if (indexInSection > 0) palette.textSecondary else palette.border,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                    }
                                                    IconButton(
                                                        onClick = { onMoveItem(item.groupId, item.exchange, item.symbol, 1) },
                                                        modifier = Modifier
                                                            .minimumInteractiveComponentSize()
                                                            .size(30.dp)
                                                            .testTag("move_down_${item.exchange}_${item.symbol}")
                                                    ) {
                                                        Icon(
                                                            imageVector = iconPack.moveDown,
                                                            contentDescription = strings.watchlistMoveDownDesc,
                                                            tint = if (indexInSection < sectionRows.lastIndex) palette.textSecondary else palette.border,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    HorizontalDivider(color = palette.border.copy(alpha = 0.2f))
                                }
                            }
                        }
                    }
                }
            }

            // Bottom centered TradingView "+ Añadir símbolo" pill button
            if (activeRows.isNotEmpty()) {
                Surface(
                    color = palette.card.copy(alpha = 0.96f),
                    shape = RoundedCornerShape(24.dp),
                    tonalElevation = 6.dp,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 14.dp)
                        .minimumInteractiveComponentSize()
                        .border(1.dp, palette.border, RoundedCornerShape(24.dp))
                        .clip(RoundedCornerShape(24.dp))
                        .clickable { onOpenSymbolSearch() }
                        .testTag("watchlist_open_symbol_search_button")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            imageVector = iconPack.add,
                            contentDescription = null,
                            tint = palette.textPrimary,
                            modifier = Modifier.size(17.dp)
                        )
                        Text(
                            text = strings.watchlistAddSymbolPill,
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.textPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }

    if (embeddedMode) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .testTag("watchlist_manager_sheet")
        ) {
            containerContent()
        }
    } else {
        Surface(
            color = palette.surface,
            shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .heightIn(max = 640.dp)
                .testTag("watchlist_manager_sheet")
        ) {
            containerContent()
        }
    }

    // Create Group Dialog
    if (showCreateDialog) {
        var newName by remember { mutableStateOf("") }
        var newColor by remember { mutableLongStateOf(WATCHLIST_COLOR_PALETTE[0]) }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            containerColor = palette.surface,
            title = { Text(strings.newWatchlistBtn, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary) },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text(strings.watchlistNameLabel) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("new_watchlist_name_input")
                    )
                    Text(strings.watchlistColorLabel, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    ColorSwatchesWithManualPicker(
                        swatches = WATCHLIST_COLOR_PALETTE,
                        selectedHex = newColor,
                        testTagPrefix = "new_watchlist_color",
                        swatchTagPrefix = "new_watchlist_color",
                        swatchSize = 26.dp,
                        onColorSelected = { newColor = it }
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateGroup(newName, newColor)
                        showCreateDialog = false
                    },
                    enabled = newName.trim().isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                    modifier = Modifier.testTag("confirm_create_watchlist_button")
                ) {
                    Text(strings.add, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) {
                    Text(strings.cancelLabel, color = palette.textSecondary)
                }
            }
        )
    }

    // Edit Group Dialog
    editingGroup?.let { grp ->
        var editName by remember(grp.id) { mutableStateOf(grp.name) }
        var editColor by remember(grp.id) { mutableLongStateOf(grp.colorHex) }
        AlertDialog(
            onDismissRequest = { editingGroup = null },
            containerColor = palette.surface,
            title = { Text(strings.editWatchlistTitle, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary) },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.verticalScroll(rememberScrollState())
                ) {
                    OutlinedTextField(
                        value = editName,
                        onValueChange = { editName = it },
                        label = { Text(strings.watchlistNameLabel) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_watchlist_name_input")
                    )
                    Text(strings.watchlistColorLabel, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    ColorSwatchesWithManualPicker(
                        swatches = WATCHLIST_COLOR_PALETTE,
                        selectedHex = editColor,
                        testTagPrefix = "edit_watchlist_color",
                        swatchTagPrefix = "edit_watchlist_color",
                        swatchSize = 26.dp,
                        onColorSelected = { editColor = it }
                    )
                    if (watchlistGroups.size > 1) {
                        OutlinedButton(
                            onClick = {
                                onDeleteGroup(grp.id)
                                editingGroup = null
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("delete_watchlist_group_button")
                        ) {
                            Icon(iconPack.delete, contentDescription = strings.deleteWatchlistBtn, tint = palette.bear, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.deleteWatchlistBtn, color = palette.bear)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRenameGroup(grp.id, editName)
                        onUpdateGroupColor(grp.id, editColor)
                        editingGroup = null
                    },
                    enabled = editName.trim().isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                    modifier = Modifier.testTag("confirm_edit_watchlist_button")
                ) {
                    Text(strings.saveScript, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingGroup = null }) {
                    Text(strings.cancelLabel, color = palette.textSecondary)
                }
            }
        )
    }

    // Row Context Menu Dialog (Long Press)
    rowActionTarget?.let { target ->
        val item = target.groupItem
        AlertDialog(
            onDismissRequest = { rowActionTarget = null },
            containerColor = palette.surface,
            title = {
                Text(
                    text = "${target.displayName} · ${target.shortName}",
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.textPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.card)
                            .clickable {
                                rowActionTarget = null
                                flagPickerTarget = target
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(iconPack.flag, contentDescription = null, tint = palette.accent, modifier = Modifier.size(18.dp))
                        Text(strings.watchlistFlagColorTitle, color = palette.textPrimary)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.card)
                            .clickable {
                                rowActionTarget = null
                                sectionEditorTarget = target
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(iconPack.menuList, contentDescription = null, tint = palette.info, modifier = Modifier.size(18.dp))
                        Text(strings.watchlistMoveToSection, color = palette.textPrimary)
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.bear.copy(alpha = 0.14f))
                            .clickable {
                                rowActionTarget = null
                                onRemoveFromGroup(item.groupId, item.exchange, item.symbol)
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(iconPack.delete, contentDescription = null, tint = palette.bear, modifier = Modifier.size(18.dp))
                        Text(strings.deleteSymbol, color = palette.bear, fontWeight = FontWeight.SemiBold)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { rowActionTarget = null }) {
                    Text(strings.cancelLabel, color = palette.textSecondary)
                }
            }
        )
    }

    // Color Flag Picker Dialog
    flagPickerTarget?.let { target ->
        val item = target.groupItem
        AlertDialog(
            onDismissRequest = { flagPickerTarget = null },
            containerColor = palette.surface,
            title = {
                Text(
                    text = "${strings.watchlistFlagColorTitle} · ${target.displayName}",
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.textPrimary
                )
            },
            text = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FLAG_COLOR_PALETTE.forEach { hex ->
                        val sel = item.flagColorHex == hex
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(Color(hex))
                                .border(
                                    if (sel) 2.5.dp else 1.dp,
                                    if (sel) Color.White else palette.border,
                                    CircleShape
                                )
                                .clickable {
                                    onUpdateItemFlag(item.groupId, item.exchange, item.symbol, hex)
                                    flagPickerTarget = null
                                }
                        ) {
                            if (sel) {
                                Icon(iconPack.check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(palette.card)
                            .border(1.dp, palette.border, CircleShape)
                            .clickable {
                                onUpdateItemFlag(item.groupId, item.exchange, item.symbol, 0L)
                                flagPickerTarget = null
                            }
                    ) {
                        Icon(iconPack.close, contentDescription = strings.watchlistFlagClear, tint = palette.textSecondary, modifier = Modifier.size(16.dp))
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { flagPickerTarget = null }) {
                    Text(strings.cancelLabel, color = palette.textSecondary)
                }
            }
        )
    }

    // Move Item To Section Dialog
    sectionEditorTarget?.let { target ->
        val item = target.groupItem
        var secInput by remember(item) { mutableStateOf(item.sectionName) }
        AlertDialog(
            onDismissRequest = { sectionEditorTarget = null },
            containerColor = palette.surface,
            title = {
                Text(strings.watchlistMoveToSection, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = secInput,
                        onValueChange = { secInput = it },
                        singleLine = true,
                        placeholder = { Text(strings.watchlistSectionPrompt, color = palette.textMuted) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (existingSections.isNotEmpty()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            existingSections.forEach { sec ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (secInput.equals(sec, true)) palette.accentDim else palette.card)
                                        .border(1.dp, if (secInput.equals(sec, true)) palette.accent else palette.border, RoundedCornerShape(6.dp))
                                        .clickable { secInput = sec }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(sec, style = MaterialTheme.typography.labelSmall, color = palette.textPrimary)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onUpdateItemSection(item.groupId, item.exchange, item.symbol, secInput.trim())
                        sectionEditorTarget = null
                    }
                ) {
                    Text(strings.saveScript, color = palette.accent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { sectionEditorTarget = null }) {
                    Text(strings.cancelLabel, color = palette.textSecondary)
                }
            }
        )
    }

    // Rename Section Dialog
    renamingSectionName?.let { oldSec ->
        var newSec by remember(oldSec) { mutableStateOf(oldSec) }
        AlertDialog(
            onDismissRequest = { renamingSectionName = null },
            containerColor = palette.surface,
            title = {
                Text(strings.editWatchlistTitle, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
            },
            text = {
                OutlinedTextField(
                    value = newSec,
                    onValueChange = { newSec = it },
                    singleLine = true,
                    placeholder = { Text(strings.watchlistSectionPrompt, color = palette.textMuted) },
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    enabled = newSec.trim().isNotEmpty(),
                    onClick = {
                        onRenameSection(resolvedGroupId, oldSec, newSec.trim())
                        renamingSectionName = null
                    }
                ) {
                    Text(strings.saveScript, color = palette.accent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { renamingSectionName = null }) {
                    Text(strings.cancelLabel, color = palette.textSecondary)
                }
            }
        )
    }
}

@Composable
private fun ViewToggleMenuItem(
    label: String,
    checked: Boolean,
    checkIcon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    val palette = LocalDegenColors.current
    DropdownMenuItem(
        text = {
            Text(
                text = label,
                color = if (checked) palette.accent else palette.textPrimary,
                fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Normal
            )
        },
        trailingIcon = if (checked) {
            {
                Icon(
                    imageVector = checkIcon,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(16.dp)
                )
            }
        } else null,
        onClick = onClick
    )
}

@Composable
private fun SymbolMonogramBadge(
    symbol: String,
    assetClass: AssetClass,
    accentFallback: Color
) {
    val clean = symbol.uppercase(Locale.US)
        .removeSuffix(".P")
        .removeSuffix("PERP")
        .removeSuffix("USDT")
        .removeSuffix("USD")
        .trim()
    val (label, bgColor, textColor) = when {
        clean.contains("BTC") -> Triple("₿", Color(0xFFF7931A), Color.White)
        clean.contains("ETH") -> Triple("Ξ", Color(0xFF627EEA), Color.White)
        clean.contains("SOL") -> Triple("S", Color(0xFF14F195), Color(0xFF0B141A))
        clean.contains("BNB") -> Triple("B", Color(0xFFF3BA2F), Color(0xFF14110A))
        clean.contains("XAU") || assetClass == AssetClass.GOLD -> Triple("Au", Color(0xFFF59E0B), Color(0xFF1A1204))
        clean.contains("SPX") || clean.contains("500") -> Triple("500", Color(0xFFDC2626), Color.White)
        clean.contains("NAS") || clean.contains("100") -> Triple("100", Color(0xFF0EA5E9), Color.White)
        clean.contains("US2000") -> Triple("2000", Color(0xFF6D28D9), Color.White)
        clean.contains("JP225") -> Triple("225", Color(0xFF2563EB), Color.White)
        clean.contains("DXY") || assetClass == AssetClass.FOREX -> Triple("$", Color(0xFF059669), Color.White)
        else -> Triple(clean.take(3).ifBlank { "TC" }, accentFallback.copy(alpha = 0.24f), Color.White)
    }
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(bgColor)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = if (label.length >= 3) 9.sp else 12.sp,
                fontWeight = FontWeight.ExtraBold
            ),
            color = textColor,
            maxLines = 1
        )
    }
}
