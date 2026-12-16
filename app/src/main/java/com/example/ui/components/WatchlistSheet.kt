package com.example.ui.components

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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

@OptIn(ExperimentalMaterial3Api::class)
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
    embeddedMode: Boolean = false
) {
    if (!embeddedMode) {
        BackHandler { onDismiss() }
    }
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current

    var query by remember { mutableStateOf("") }
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingGroup by remember { mutableStateOf<WatchlistGroupEntity?>(null) }

    val selectedGroup = remember(watchlistGroups, activeGroupId) {
        watchlistGroups.firstOrNull { it.id == activeGroupId } ?: watchlistGroups.firstOrNull()
    }

    val entityLookup = remember(watchlist) {
        watchlist.associateBy { "${it.exchange}|${it.symbol.uppercase()}" }
    }

    val groupCounts = remember(watchlistGroupItems) {
        watchlistGroupItems.groupingBy { it.groupId }.eachCount()
    }

    val activeRows = remember(selectedGroup, watchlistGroupItems, entityLookup, customProviders, query) {
        val gId = selectedGroup?.id ?: return@remember emptyList()
        val q = query.trim()
        val raw = watchlistGroupItems
            .filter { it.groupId == gId }
            .sortedBy { it.sortOrder }
            .map { gi ->
                val meta = entityLookup["${gi.exchange}|${gi.symbol.uppercase()}"]
                val shortName = ProviderCatalog.shortNameFor(gi.exchange, customProviders)
                val cls = meta?.assetClass
                    ?.let { runCatching { AssetClass.valueOf(it) }.getOrNull() }
                    ?: AssetClass.CRYPTO
                ResolvedWatchlistRow(
                    groupItem = gi,
                    meta = meta,
                    displayName = meta?.displayName ?: gi.symbol,
                    description = meta?.description ?: "${gi.symbol} ($shortName)",
                    shortName = shortName,
                    assetClass = cls,
                    minTick = meta?.minTick ?: 0.01
                )
            }
        if (q.isEmpty()) {
            raw
        } else {
            raw.filter { row ->
                SymbolCatalogService.matchesMarketQuery(
                    query = q,
                    symbol = row.groupItem.symbol,
                    displayName = row.displayName,
                    description = row.description,
                    providerShortName = row.shortName
                )
            }
        }
    }

    val containerContent: @Composable () -> Unit = {
        val density = LocalDensity.current
        val isImeVisible = WindowInsets.ime.getBottom(density) > 0
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val compactHeight = maxHeight < 420.dp || isImeVisible
            Column(
                modifier = Modifier.padding(if (embeddedMode) 12.dp else 16.dp)
            ) {
            // Top header (standalone only — MarketsHubSheet provides the shared header/refresh/close row)
            if (!embeddedMode) {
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
                        if (selectedGroup != null) {
                            Box(
                                modifier = Modifier
                                    .size(11.dp)
                                    .clip(CircleShape)
                                    .background(Color(selectedGroup.colorHex))
                            )
                        }
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = strings.watchlistManagerTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = palette.textPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                if (isLoadingTickers) {
                                    CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 1.6.dp, color = palette.accent)
                                }
                            }
                            if (!compactHeight) {
                                Text(
                                    text = strings.watchlistSwipeDeleteHint,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = palette.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onRefreshTickers,
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("refresh_watchlist_tickers_btn")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = strings.searchRefreshLabel, tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                        }
                        IconButton(
                            onClick = { onOpenSymbolSearch() },
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("watchlist_open_symbol_search_button")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = strings.watchlistOpenSearchBtn, tint = palette.accent, modifier = Modifier.size(20.dp))
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("close_watchlist_button")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close", tint = palette.textSecondary)
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))
            }

            // Multi-list colored tabs + New List / Edit Active List controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                watchlistGroups.forEach { grp ->
                    val isSel = grp.id == selectedGroup?.id
                    val grpColor = Color(grp.colorHex)
                    val cnt = groupCounts[grp.id] ?: 0
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier
                            .testTag("watchlist_group_tab_${grp.id}")
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSel) grpColor.copy(alpha = 0.16f) else palette.card)
                            .border(
                                width = if (isSel) 1.4.dp else 1.dp,
                                color = if (isSel) grpColor else palette.border,
                                shape = RoundedCornerShape(10.dp)
                            )
                            .clickable { onSelectGroup(grp.id) }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(grpColor)
                        )
                        Text(
                            text = "${grp.name} ($cnt)",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isSel) palette.textPrimary else palette.textSecondary,
                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .testTag("new_watchlist_group_button")
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.accentDim)
                        .border(1.dp, palette.accent.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                        .clickable { showCreateDialog = true }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = strings.newWatchlistBtn, tint = palette.accent, modifier = Modifier.size(14.dp))
                    Text(strings.newWatchlistBtn, style = MaterialTheme.typography.labelSmall, color = palette.accent, fontWeight = FontWeight.Bold)
                }

                if (selectedGroup != null) {
                    IconButton(
                        onClick = { editingGroup = selectedGroup },
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(palette.card)
                            .border(1.dp, palette.border, RoundedCornerShape(8.dp))
                            .testTag("edit_active_watchlist_group_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = strings.editWatchlistTitle,
                            tint = palette.textSecondary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // Quick filter inside active watchlist (keeps watchlist_search_input testTag)
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(strings.searchSymbolHint, style = MaterialTheme.typography.bodySmall, color = palette.textMuted) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(18.dp)) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
                        }
                    }
                },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = selectedGroup?.let { Color(it.colorHex) } ?: palette.accent,
                    unfocusedBorderColor = palette.border,
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("watchlist_search_input")
            )

            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = palette.border)

            if (activeRows.isEmpty()) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 26.dp, horizontal = 12.dp)
                        .testTag("empty_watchlist_group_box")
                ) {
                    Text(
                        text = strings.emptyWatchlistGroupHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted
                    )
                    Button(
                        onClick = onOpenSymbolSearch,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                        modifier = Modifier.testTag("empty_watchlist_search_cta")
                    ) {
                        Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.watchlistOpenSearchBtn, fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                // TradingView-style Watchlist Column Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                        .testTag("watchlist_columns_header")
                ) {
                    Text(
                        text = strings.watchlistColSymbol,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                        color = palette.textMuted,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = strings.watchlistColLast,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                            color = palette.textMuted,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "/",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                            color = palette.textMuted.copy(alpha = 0.6f)
                        )
                        Text(
                            text = strings.watchlistColChgPct,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                            color = palette.textMuted,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.End,
                            modifier = Modifier.widthIn(min = 58.dp)
                        )
                    }
                }
                HorizontalDivider(color = palette.border.copy(alpha = 0.5f))

                LazyColumn(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .heightIn(min = 120.dp)
                        .testTag("watchlist_group_items_list")
                ) {
                    itemsIndexed(
                        items = activeRows,
                        key = { _, row -> "${row.groupItem.groupId}_${row.groupItem.exchange}_${row.groupItem.symbol}" }
                    ) { index, row ->
                        val item = row.groupItem
                        val quote = tickerQuotes[SymbolCatalogService.tickerKey(item.exchange, item.symbol)]
                        val isSelected = item.exchange == activeProviderId && item.symbol.equals(activeSymbol, ignoreCase = true)
                        val groupColor = selectedGroup?.let { Color(it.colorHex) } ?: palette.accent
                        val isPos = (quote?.change24hPct ?: 0.0) >= 0.0
                        val chgColor = if (isPos) palette.bull else palette.bear
                        val chgPillTextColor = if (isPos) palette.onBull else palette.onBear
                        val sign = if (isPos) "+" else ""
                        val monogram = remember(row.displayName, item.symbol) {
                            val base = row.displayName.substringBefore("/").substringBefore("-").substringBefore(":").trim()
                            val clean = base.filter { it.isLetterOrDigit() }
                            clean.take(2).uppercase().ifBlank { item.symbol.take(2).uppercase() }
                        }
                        val badgeTint = if (isSelected) palette.accent else groupColor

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
                                    contentAlignment = Alignment.CenterEnd,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(palette.bear.copy(alpha = 0.22f))
                                        .padding(horizontal = 16.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = strings.deleteSymbol,
                                        tint = palette.bear
                                    )
                                }
                            },
                            modifier = Modifier.testTag("watchlist_swipe_${item.exchange}_${item.symbol}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("watchlist_group_row_${item.exchange}_${item.symbol}")
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) groupColor.copy(alpha = 0.12f) else palette.surface)
                                    .clickable {
                                        onSelectMarket(item.exchange, item.symbol)
                                        onDismiss()
                                    }
                                    .padding(horizontal = 6.dp, vertical = 9.dp)
                            ) {
                                // Left active marker bar
                                Box(
                                    modifier = Modifier
                                        .width(2.5.dp)
                                        .height(28.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(if (isSelected) groupColor else Color.Transparent)
                                )
                                Spacer(Modifier.width(5.dp))

                                // 30dp circular TradingView-style ticker monogram badge
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (palette.isMonochrome) palette.cardElevated
                                            else badgeTint.copy(alpha = 0.16f)
                                        )
                                        .border(
                                            1.dp,
                                            if (isSelected) palette.accent else palette.border.copy(alpha = 0.7f),
                                            CircleShape
                                        )
                                ) {
                                    Text(
                                        text = monogram,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        ),
                                        color = if (palette.isMonochrome) {
                                            palette.textPrimary
                                        } else if (badgeTint.luminance() < 0.25f) {
                                            palette.textPrimary
                                        } else {
                                            badgeTint
                                        },
                                        maxLines = 1
                                    )
                                }
                                Spacer(Modifier.width(8.dp))

                                // Left: Symbol + Exchange tag + Asset class sublabel
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Text(
                                            text = row.displayName,
                                            style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.5.sp),
                                            color = palette.textPrimary,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = row.shortName,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                            color = palette.textSecondary,
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(palette.card)
                                                .border(0.6.dp, palette.border.copy(alpha = 0.55f), RoundedCornerShape(4.dp))
                                                .padding(horizontal = 4.dp, vertical = 1.dp)
                                        )
                                    }
                                    val (clsLabel, clsColor) = assetClassBadge(row.assetClass, strings, palette)
                                    Text(
                                        text = clsLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                        color = clsColor.copy(alpha = 0.88f),
                                        maxLines = 1
                                    )
                                }

                                // Right: TradingView tabular price + net change + solid fixed-width % pill
                                if (quote != null) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.padding(end = 4.dp)
                                    ) {
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = PineTechnicalLib.formatPrice(quote.lastPrice, row.minTick),
                                                style = MaterialTheme.typography.labelLarge.copy(
                                                    fontFamily = JetBrainsMonoFamily,
                                                    fontSize = 12.5.sp,
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                color = palette.textPrimary,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1
                                            )
                                            Text(
                                                text = formatNetPriceChange(quote, row.minTick),
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = JetBrainsMonoFamily,
                                                    fontSize = 9.5.sp,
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
                                } else {
                                    Text(
                                        text = "—",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = palette.textMuted,
                                        modifier = Modifier.padding(end = 10.dp)
                                    )
                                }

                                if (query.isBlank() && activeRows.size > 1) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(
                                            onClick = { onMoveItem(item.groupId, item.exchange, item.symbol, -1) },
                                            enabled = index > 0,
                                            modifier = Modifier
                                                .size(26.dp)
                                                .testTag("move_up_${item.exchange}_${item.symbol}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.ArrowUpward,
                                                contentDescription = strings.watchlistMoveUpDesc,
                                                tint = if (index > 0) palette.textSecondary else palette.border,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { onMoveItem(item.groupId, item.exchange, item.symbol, 1) },
                                            enabled = index < activeRows.lastIndex,
                                            modifier = Modifier
                                                .size(26.dp)
                                                .testTag("move_down_${item.exchange}_${item.symbol}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.ArrowDownward,
                                                contentDescription = strings.watchlistMoveDownDesc,
                                                tint = if (index < activeRows.lastIndex) palette.textSecondary else palette.border,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        HorizontalDivider(color = palette.border.copy(alpha = 0.35f))
                    }
                }
            }
            }
        }
    }

    if (embeddedMode) {
        Box(modifier = Modifier.fillMaxWidth().testTag("watchlist_manager_sheet")) {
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
                            Icon(Icons.Default.Delete, contentDescription = strings.deleteWatchlistBtn, tint = palette.bear, modifier = Modifier.size(16.dp))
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
}

@Composable
fun MarketsHubSheet(
    initialTab: Int = 0,
    watchlist: List<WatchlistEntity>,
    watchlistGroups: List<WatchlistGroupEntity>,
    watchlistGroupItems: List<WatchlistGroupItemEntity>,
    activeGroupId: String,
    customProviders: List<CustomProviderEntity>,
    apiConnections: List<com.example.data.local.ApiConnectionEntity>,
    remoteCatalog: List<com.example.data.network.RemoteSymbolEntry>,
    tickerQuotes: Map<String, MarketTickerQuote>,
    isLoadingCatalog: Boolean,
    isLoadingTickers: Boolean,
    hiddenProviderIds: Set<String>,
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
    onToggleFavorite: (WatchlistEntity) -> Unit,
    onAddCustomSymbol: (providerId: String, symbol: String) -> Unit,
    onSelectRemoteSymbol: (com.example.data.network.RemoteSymbolEntry) -> Unit,
    onAddSymbolToGroup: (
        groupId: String,
        providerId: String,
        symbol: String,
        displayName: String,
        description: String,
        assetClass: AssetClass,
        minTick: Double
    ) -> Unit,
    onRefreshTickers: () -> Unit,
    onRefreshCatalog: () -> Unit,
    onRefreshCatalogIfNeeded: () -> Unit,
    onOpenBrokersHub: () -> Unit,
    onDeleteSymbol: (WatchlistEntity) -> Unit,
    multiChartEnabled: Boolean = false,
    editingSecondaryPane: Boolean = false,
    onSelectTargetPane: (isSecondary: Boolean) -> Unit = {},
    secondaryProviderId: String = activeProviderId,
    secondarySymbol: String = activeSymbol,
    secondaryDisplayName: String = secondarySymbol,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current
    var activeTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 1)) }

    Surface(
        color = palette.surface,
        shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .heightIn(max = 660.dp)
            .testTag("markets_hub_sheet")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 8.dp, top = 10.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    listOf(
                        0 to strings.marketsTabLists,
                        1 to strings.marketsTabExplore
                    ).forEach { (idx, label) ->
                        val sel = activeTab == idx
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 38.dp)
                                .testTag(if (idx == 0) "markets_tab_lists" else "markets_tab_explore")
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (sel) palette.accentDim else palette.card)
                                .border(1.dp, if (sel) palette.accent else palette.border, RoundedCornerShape(10.dp))
                                .clickable {
                                    activeTab = idx
                                    if (idx == 1) onRefreshCatalogIfNeeded() else onRefreshTickers()
                                }
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (sel) palette.accent else palette.textSecondary,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Spacer(Modifier.width(6.dp))
                val hubRefreshing = if (activeTab == 0) isLoadingTickers else isLoadingCatalog
                IconButton(
                    onClick = { if (activeTab == 0) onRefreshTickers() else onRefreshCatalog() },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag(if (activeTab == 0) "refresh_watchlist_tickers_btn" else "refresh_catalog_button")
                ) {
                    if (hubRefreshing) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 1.8.dp, color = palette.accent)
                    } else {
                        Icon(Icons.Default.Refresh, contentDescription = strings.searchRefreshLabel, tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("close_watchlist_button")
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = palette.textSecondary)
                }
            }
            HorizontalDivider(color = palette.border.copy(alpha = 0.6f))

            if (activeTab == 0) {
                WatchlistSheet(
                    watchlist = watchlist,
                    watchlistGroups = watchlistGroups,
                    watchlistGroupItems = watchlistGroupItems,
                    activeGroupId = activeGroupId,
                    customProviders = customProviders,
                    tickerQuotes = tickerQuotes,
                    isLoadingTickers = isLoadingTickers,
                    activeProviderId = activeProviderId,
                    activeSymbol = activeSymbol,
                    onSelectGroup = onSelectGroup,
                    onCreateGroup = onCreateGroup,
                    onRenameGroup = onRenameGroup,
                    onUpdateGroupColor = onUpdateGroupColor,
                    onDeleteGroup = onDeleteGroup,
                    onMoveItem = onMoveItem,
                    onRemoveFromGroup = onRemoveFromGroup,
                    onSelectMarket = onSelectMarket,
                    onRefreshTickers = onRefreshTickers,
                    onOpenSymbolSearch = {
                        activeTab = 1
                        onRefreshCatalogIfNeeded()
                    },
                    onDismiss = onDismiss,
                    embeddedMode = true
                )
            } else {
                GlobalSymbolSearchSheet(
                    watchlist = watchlist,
                    watchlistGroups = watchlistGroups,
                    customProviders = customProviders,
                    apiConnections = apiConnections,
                    remoteCatalog = remoteCatalog,
                    tickerQuotes = tickerQuotes,
                    isLoadingCatalog = isLoadingCatalog,
                    isLoadingTickers = isLoadingTickers,
                    hiddenProviderIds = hiddenProviderIds,
                    activeProviderId = activeProviderId,
                    activeSymbol = activeSymbol,
                    onSelectMarket = onSelectMarket,
                    onToggleFavorite = onToggleFavorite,
                    onAddCustomSymbol = onAddCustomSymbol,
                    onSelectRemoteSymbol = onSelectRemoteSymbol,
                    onAddSymbolToGroup = onAddSymbolToGroup,
                    onRefreshCatalog = onRefreshCatalog,
                    onOpenBrokersHub = onOpenBrokersHub,
                    onDismiss = onDismiss,
                    onDeleteSymbol = onDeleteSymbol,
                    multiChartEnabled = multiChartEnabled,
                    editingSecondaryPane = editingSecondaryPane,
                    onSelectTargetPane = onSelectTargetPane,
                    secondaryProviderId = secondaryProviderId,
                    secondarySymbol = secondarySymbol,
                    secondaryDisplayName = secondaryDisplayName,
                    embeddedMode = true
                )
            }
        }
    }
}
