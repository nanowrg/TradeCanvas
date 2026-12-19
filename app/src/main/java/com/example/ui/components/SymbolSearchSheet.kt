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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.ApiConnectionEntity
import com.example.data.local.CustomProviderEntity
import com.example.data.local.WatchlistEntity
import com.example.data.local.WatchlistGroupEntity
import com.example.data.local.WatchlistGroupItemEntity
import com.example.data.network.MarketTickerQuote
import com.example.data.network.ProviderCatalog
import com.example.data.network.RemoteSymbolEntry
import com.example.data.network.SymbolCatalogService
import com.example.engine.pine.PineTechnicalLib
import com.example.i18n.LocalStrings
import com.example.model.AssetClass
import com.example.ui.theme.LocalDegenColors
import com.example.ui.theme.LocalIconPack
import java.util.Locale

private data class PendingListTarget(
    val providerId: String,
    val symbol: String,
    val displayName: String,
    val description: String,
    val assetClass: AssetClass,
    val minTick: Double
)

@Composable
fun GlobalSymbolSearchSheet(
    watchlist: List<WatchlistEntity>,
    watchlistGroups: List<WatchlistGroupEntity> = emptyList(),
    customProviders: List<CustomProviderEntity>,
    apiConnections: List<ApiConnectionEntity> = emptyList(),
    remoteCatalog: List<RemoteSymbolEntry> = emptyList(),
    tickerQuotes: Map<String, MarketTickerQuote> = emptyMap(),
    isLoadingCatalog: Boolean = false,
    isLoadingTickers: Boolean = false,
    hiddenProviderIds: Set<String> = emptySet(),
    activeProviderId: String,
    activeSymbol: String,
    onSelectMarket: (providerId: String, symbol: String) -> Unit,
    onToggleFavorite: (WatchlistEntity) -> Unit,
    onAddCustomSymbol: (providerId: String, symbol: String) -> Unit,
    onSelectRemoteSymbol: (RemoteSymbolEntry) -> Unit = { onAddCustomSymbol(it.providerId, it.symbol) },
    onAddSymbolToGroup: (
        groupId: String,
        providerId: String,
        symbol: String,
        displayName: String,
        description: String,
        assetClass: AssetClass,
        minTick: Double
    ) -> Unit = { _, _, _, _, _, _, _ -> },
    onRefreshCatalog: () -> Unit = {},
    onOpenBrokersHub: () -> Unit,
    onDismiss: () -> Unit,
    onDeleteSymbol: (WatchlistEntity) -> Unit = {},
    multiChartEnabled: Boolean = false,
    editingSecondaryPane: Boolean = false,
    onSelectTargetPane: (isSecondary: Boolean) -> Unit = {},
    secondaryProviderId: String = activeProviderId,
    secondarySymbol: String = activeSymbol,
    secondaryDisplayName: String = secondarySymbol,
    embeddedMode: Boolean = false,
    watchlistGroupItems: List<WatchlistGroupItemEntity> = emptyList(),
    onAddSymbolToGroupInSection: ((
        groupId: String,
        providerId: String,
        symbol: String,
        displayName: String,
        description: String,
        assetClass: AssetClass,
        minTick: Double,
        sectionName: String
    ) -> Unit)? = null
) {
    if (!embeddedMode) {
        BackHandler { onDismiss() }
    }
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current
    val iconPack = LocalIconPack.current

    val targetProviderId = if (multiChartEnabled && editingSecondaryPane) secondaryProviderId else activeProviderId
    val targetSymbol = if (multiChartEnabled && editingSecondaryPane) secondarySymbol else activeSymbol

    val enabledProviderIds = remember(apiConnections, customProviders, hiddenProviderIds, activeProviderId, secondaryProviderId) {
        val candidateIds = (ProviderCatalog.builtInProviders.map { it.providerId } +
            customProviders.map { it.providerId }).toSet()
        candidateIds.filterTo(LinkedHashSet()) { pid ->
            ProviderCatalog.isProviderEnabledForSearch(
                providerId = pid,
                apiConnections = apiConnections,
                customProviders = customProviders,
                hiddenProviderIds = hiddenProviderIds,
                activeProviderId = activeProviderId
            ) || (multiChartEnabled && pid == secondaryProviderId)
        }
    }

    val allProviderSpecs = remember(customProviders, enabledProviderIds) {
        (ProviderCatalog.builtInProviders + customProviders.mapNotNull {
            ProviderCatalog.findSpec(it.providerId, customProviders)
        }).filter { it.providerId in enabledProviderIds }
    }

    var query by remember { mutableStateOf("") }
    var filterMode by remember(enabledProviderIds) { mutableStateOf<WatchlistFilterMode>(WatchlistFilterMode.All) }
    var assetFilter by remember { mutableStateOf<AssetClass?>(null) }
    var sortMode by remember { mutableStateOf(WatchlistSortMode.SAVED_ORDER) }
    var pendingListTarget by remember { mutableStateOf<PendingListTarget?>(null) }
    var customTargetProviderId by remember(targetProviderId, allProviderSpecs) {
        mutableStateOf(
            if (targetProviderId in enabledProviderIds) targetProviderId
            else allProviderSpecs.firstOrNull()?.providerId ?: targetProviderId
        )
    }

    val effectiveTargetProvider = when (val mode = filterMode) {
        is WatchlistFilterMode.Provider -> mode.providerId
        else -> customTargetProviderId
    }

    val activeWatchlistItem = remember(watchlist, targetProviderId, targetSymbol) {
        watchlist.firstOrNull { it.exchange == targetProviderId && it.symbol.equals(targetSymbol, ignoreCase = true) }
    }
    val activeQuote = tickerQuotes[SymbolCatalogService.tickerKey(targetProviderId, targetSymbol)]

    val filtered = remember(watchlist, query, filterMode, assetFilter, sortMode, tickerQuotes, enabledProviderIds, customProviders) {
        val q = query.trim()
        val matching = watchlist.filter { item ->
            val visibleProvider = item.exchange in enabledProviderIds
            val matchFilter = when (val mode = filterMode) {
                WatchlistFilterMode.All -> true
                WatchlistFilterMode.Favorites -> item.isFavorite
                is WatchlistFilterMode.Provider -> item.exchange == mode.providerId
            }
            val matchAsset = assetFilter == null || item.assetClass.equals(assetFilter?.name, ignoreCase = true)
            val shortName = ProviderCatalog.shortNameFor(item.exchange, customProviders)
            val matchQ = SymbolCatalogService.matchesMarketQuery(
                query = q,
                symbol = item.symbol,
                displayName = item.displayName,
                description = item.description,
                providerShortName = shortName
            )
            visibleProvider && matchFilter && matchAsset && matchQ
        }
        val baseOrdered = if (q.isEmpty()) matching else {
            val qUpper = q.uppercase()
            matching.sortedWith(
                compareBy<WatchlistEntity>(
                    { if (it.symbol.uppercase().startsWith(qUpper)) 0 else 1 },
                    { if (it.isFavorite) 0 else 1 },
                    { it.sortOrder },
                    { it.symbol }
                )
            )
        }
        when (sortMode) {
            WatchlistSortMode.SAVED_ORDER -> baseOrdered
            WatchlistSortMode.SYMBOL_AZ -> baseOrdered.sortedBy { it.symbol }
            WatchlistSortMode.CHANGE_DESC -> baseOrdered.sortedByDescending {
                tickerQuotes[SymbolCatalogService.tickerKey(it.exchange, it.symbol)]?.change24hPct ?: Double.NEGATIVE_INFINITY
            }
            WatchlistSortMode.CHANGE_ASC -> baseOrdered.sortedBy {
                tickerQuotes[SymbolCatalogService.tickerKey(it.exchange, it.symbol)]?.change24hPct ?: Double.POSITIVE_INFINITY
            }
            WatchlistSortMode.VOLUME_DESC -> baseOrdered.sortedByDescending {
                tickerQuotes[SymbolCatalogService.tickerKey(it.exchange, it.symbol)]?.volume24hQuote ?: -1.0
            }
        }
    }

    val filteredRemote = remember(remoteCatalog, watchlist, query, filterMode, assetFilter, sortMode, tickerQuotes, enabledProviderIds) {
        if (filterMode is WatchlistFilterMode.Favorites) {
            emptyList()
        } else {
            val q = query.trim()
            val qUpper = q.uppercase()
            val targetPid = (filterMode as? WatchlistFilterMode.Provider)?.providerId
            val savedKeys = HashSet<String>(watchlist.size * 2).apply {
                watchlist.forEach { add("${it.exchange}|${it.symbol.uppercase()}") }
            }
            val limit = if (q.isEmpty()) 80 else 200
            val matched = ArrayList<RemoteSymbolEntry>(64)
            for (entry in remoteCatalog) {
                if (entry.providerId !in enabledProviderIds) continue
                if (targetPid != null && entry.providerId != targetPid) continue
                if (assetFilter != null && entry.assetClass != assetFilter) continue
                if ("${entry.providerId}|${entry.symbol.uppercase()}" in savedKeys) continue
                val hit = SymbolCatalogService.matchesMarketQuery(
                    query = q,
                    symbol = entry.symbol,
                    displayName = entry.displayName,
                    description = entry.description,
                    providerShortName = entry.providerShortName,
                    extraSearchKey = entry.searchKey
                )
                if (!hit) continue
                matched.add(entry)
            }
            val qOrdered = if (qUpper.isNotEmpty()) {
                matched.sortedWith(
                    compareBy<RemoteSymbolEntry>(
                        { if (it.symbol.uppercase().startsWith(qUpper) || it.baseAsset.uppercase().startsWith(qUpper)) 0 else 1 },
                        { if (it.quoteAsset == "USDT" || it.quoteAsset == "USD") 0 else 1 },
                        { it.symbol }
                    )
                )
            } else matched
            val sorted = when (sortMode) {
                WatchlistSortMode.SAVED_ORDER -> qOrdered
                WatchlistSortMode.SYMBOL_AZ -> qOrdered.sortedBy { it.symbol }
                WatchlistSortMode.CHANGE_DESC -> qOrdered.sortedByDescending {
                    tickerQuotes[SymbolCatalogService.tickerKey(it.providerId, it.symbol)]?.change24hPct ?: Double.NEGATIVE_INFINITY
                }
                WatchlistSortMode.CHANGE_ASC -> qOrdered.sortedBy {
                    tickerQuotes[SymbolCatalogService.tickerKey(it.providerId, it.symbol)]?.change24hPct ?: Double.POSITIVE_INFINITY
                }
                WatchlistSortMode.VOLUME_DESC -> qOrdered.sortedByDescending {
                    tickerQuotes[SymbolCatalogService.tickerKey(it.providerId, it.symbol)]?.volume24hQuote ?: -1.0
                }
            }
            if (sorted.size > limit) sorted.subList(0, limit) else sorted
        }
    }

    val cleanCustomCandidate = remember(query) {
        query.trim().uppercase().replace(" ", "")
    }
    val hasExactCandidateMatch = remember(cleanCustomCandidate, effectiveTargetProvider, filtered, filteredRemote) {
        if (cleanCustomCandidate.isBlank()) true
        else {
            filtered.any { it.exchange == effectiveTargetProvider && it.symbol.equals(cleanCustomCandidate, true) } ||
                filteredRemote.any { it.providerId == effectiveTargetProvider && it.symbol.equals(cleanCustomCandidate, true) }
        }
    }

    val searchBody: @Composable () -> Unit = {
        val density = LocalDensity.current
        val isImeVisible = WindowInsets.ime.getBottom(density) > 0
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val compactHeight = maxHeight < 430.dp || isImeVisible
            Column(
                modifier = Modifier.padding(if (embeddedMode) 12.dp else 16.dp)
            ) {
            if (embeddedMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (isLoadingCatalog) {
                            CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 1.6.dp, color = palette.accent)
                        } else if (remoteCatalog.isNotEmpty()) {
                            val enabledCount = remoteCatalog.count { it.providerId in enabledProviderIds }
                            Text(
                                text = "$enabledCount ${strings.fullCatalogCountSuffix}",
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accent
                            )
                        }
                    }
                    FilterChip(
                        selected = false,
                        onClick = {
                            onDismiss()
                            onOpenBrokersHub()
                        },
                        leadingIcon = { Icon(iconPack.key, contentDescription = null, tint = palette.accent, modifier = Modifier.size(14.dp)) },
                        label = { Text("+ API / Broker", color = palette.accent) }
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(strings.symbolSearchTitle, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                            if (isLoadingCatalog) {
                                CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 1.6.dp, color = palette.accent)
                            } else if (remoteCatalog.isNotEmpty()) {
                                val enabledCount = remoteCatalog.count { it.providerId in enabledProviderIds }
                                Text(
                                    text = "$enabledCount ${strings.fullCatalogCountSuffix}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.accent
                                )
                            }
                        }
                        if (!compactHeight) {
                            Text(strings.symbolSearchSub, style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onRefreshCatalog,
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("refresh_catalog_button")
                        ) {
                            Icon(iconPack.refresh, contentDescription = strings.searchRefreshLabel, tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                        }
                        FilterChip(
                            selected = false,
                            onClick = {
                                onDismiss()
                                onOpenBrokersHub()
                            },
                            leadingIcon = { Icon(iconPack.key, contentDescription = null, tint = palette.accent, modifier = Modifier.size(14.dp)) },
                            label = { Text("+ API / Broker", color = palette.accent) }
                        )
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.minimumInteractiveComponentSize().testTag("close_watchlist_button")
                        ) {
                            Icon(iconPack.close, contentDescription = "Close", tint = palette.textSecondary)
                        }
                    }
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(strings.searchSymbolHint, style = MaterialTheme.typography.bodyMedium, color = palette.textMuted) },
                leadingIcon = { Icon(iconPack.search, contentDescription = null, tint = palette.textSecondary) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(iconPack.close, contentDescription = "Clear", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                        }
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
                    .testTag("watchlist_search_input")
            )

            // Category quick filter pills (Todos, Cripto, Oro, Índices, Forex, Acciones)
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                val categoryOptions = listOf(
                    null to strings.assetAllLabel,
                    AssetClass.CRYPTO to strings.assetCrypto,
                    AssetClass.GOLD to strings.assetGold,
                    AssetClass.INDEX to strings.assetIndex,
                    AssetClass.FOREX to strings.assetForex,
                    AssetClass.STOCK to strings.assetStock
                )
                categoryOptions.forEach { (cls, label) ->
                    val sel = assetFilter == cls
                    val tag = "symbol_cat_${cls?.name ?: "ALL"}"
                    Box(
                        modifier = Modifier
                            .testTag(tag)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (sel) palette.accentDim else palette.card)
                            .border(1.dp, if (sel) palette.accent else palette.border, RoundedCornerShape(8.dp))
                            .clickable { assetFilter = cls }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                            color = if (sel) palette.accent else palette.textSecondary,
                            fontWeight = if (sel) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }

            if (multiChartEnabled) {
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("watchlist_pane_target_row"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = strings.multiChartSelectPanePairHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                    val primarySelected = !editingSecondaryPane
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 34.dp)
                            .testTag("watchlist_target_primary_chip")
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (primarySelected) palette.accentDim else palette.card)
                            .border(
                                1.dp,
                                if (primarySelected) palette.accent else palette.border,
                                RoundedCornerShape(8.dp)
                            )
                            .clickable { onSelectTargetPane(false) }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "▲ ${strings.multiChartPanePrimary} (${strings.multiChartTopLabel}): $activeSymbol",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                            color = if (primarySelected) palette.accent else palette.textSecondary,
                            fontWeight = if (primarySelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    val secondarySelected = editingSecondaryPane
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 34.dp)
                            .testTag("watchlist_target_secondary_chip")
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (secondarySelected) palette.accentDim else palette.card)
                            .border(
                                1.dp,
                                if (secondarySelected) palette.accent else palette.border,
                                RoundedCornerShape(8.dp)
                            )
                            .clickable { onSelectTargetPane(true) }
                            .padding(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "▼ ${strings.multiChartPaneSecondary} (${strings.multiChartBottomLabel}): $secondaryDisplayName",
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                            color = if (secondarySelected) palette.accent else palette.textSecondary,
                            fontWeight = if (secondarySelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (!compactHeight && (activeQuote != null || activeWatchlistItem != null)) {
                Spacer(Modifier.height(6.dp))
                val activeShort = ProviderCatalog.shortNameFor(targetProviderId, customProviders)
                val activeTick = activeWatchlistItem?.minTick ?: 0.01
                val isPos = (activeQuote?.change24hPct ?: 0.0) >= 0.0
                val chgColor = if (isPos) palette.bull else palette.bear
                Surface(
                    color = palette.card,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, palette.accent.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                        .testTag("watchlist_active_market_card")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (activeWatchlistItem != null) {
                                    IconButton(
                                        onClick = { onToggleFavorite(activeWatchlistItem) },
                                        modifier = Modifier.size(26.dp).testTag("watchlist_active_fav_button")
                                    ) {
                                        Icon(
                                            imageVector = if (activeWatchlistItem.isFavorite) iconPack.starFilled else iconPack.starOutline,
                                            contentDescription = "Favorite active symbol",
                                            tint = if (activeWatchlistItem.isFavorite) palette.accent else palette.textMuted,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = activeWatchlistItem?.displayName ?: targetSymbol,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.textPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = activeShort,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = palette.textSecondary,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(palette.surface)
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                            if (activeQuote != null) {
                                val sign = if (activeQuote.change24hPct >= 0.0) "+" else ""
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = PineTechnicalLib.formatPrice(activeQuote.lastPrice, activeTick),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = chgColor,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "$sign${"%.2f".format(Locale.US, activeQuote.change24hPct)}%",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                        color = chgColor,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(5.dp))
                                            .background(chgColor.copy(alpha = 0.14f))
                                            .padding(horizontal = 5.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        if (activeQuote != null && (activeQuote.high24h != null || activeQuote.low24h != null || activeQuote.volume24hQuote != null)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                activeQuote.high24h?.let { h ->
                                    Text(
                                        text = "${strings.high24hLabel}: ${PineTechnicalLib.formatPrice(h, activeTick)}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = palette.textSecondary
                                    )
                                }
                                activeQuote.low24h?.let { l ->
                                    Text(
                                        text = "${strings.low24hLabel}: ${PineTechnicalLib.formatPrice(l, activeTick)}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = palette.textSecondary
                                    )
                                }
                                activeQuote.volume24hQuote?.let { v ->
                                    Text(
                                        text = "${strings.vol24hLabel}: ${formatCompactQuoteVolume(v)}",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = palette.accent
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            // Provider filter strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = filterMode is WatchlistFilterMode.Favorites,
                    onClick = {
                        filterMode = if (filterMode is WatchlistFilterMode.Favorites) {
                            WatchlistFilterMode.All
                        } else {
                            WatchlistFilterMode.Favorites
                        }
                    },
                    label = { Text(strings.favoritesOnly) },
                    leadingIcon = { Icon(iconPack.starFilled, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("filter_favorites_chip"),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = palette.accentDim,
                        selectedLabelColor = palette.accent
                    )
                )
                FilterChip(
                    selected = filterMode is WatchlistFilterMode.All,
                    onClick = { filterMode = WatchlistFilterMode.All },
                    label = { Text(strings.allExchanges) },
                    modifier = Modifier.testTag("filter_all_chip"),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = palette.accentDim,
                        selectedLabelColor = palette.accent
                    )
                )
                allProviderSpecs.forEach { spec ->
                    val isSelected = (filterMode as? WatchlistFilterMode.Provider)?.providerId == spec.providerId
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            if (isSelected) {
                                filterMode = WatchlistFilterMode.All
                            } else {
                                filterMode = WatchlistFilterMode.Provider(spec.providerId)
                                customTargetProviderId = spec.providerId
                            }
                        },
                        label = { Text(spec.shortName) },
                        modifier = Modifier.testTag("filter_provider_${spec.providerId}"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = palette.accentDim,
                            selectedLabelColor = palette.accent
                        )
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val assetLabel = when (assetFilter) {
                        null -> strings.assetAllLabel
                        AssetClass.CRYPTO -> strings.assetCrypto
                        AssetClass.GOLD -> strings.assetGold
                        AssetClass.INDEX -> strings.assetIndex
                        AssetClass.FOREX -> strings.assetForex
                        AssetClass.STOCK -> strings.assetStock
                    }
                    Box(
                        modifier = Modifier
                            .testTag("watchlist_asset_filter_chip")
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (assetFilter != null) palette.accentDim else palette.card)
                            .border(1.dp, if (assetFilter != null) palette.accent else palette.border, RoundedCornerShape(6.dp))
                            .clickable {
                                assetFilter = when (assetFilter) {
                                    null -> AssetClass.CRYPTO
                                    AssetClass.CRYPTO -> AssetClass.GOLD
                                    AssetClass.GOLD -> AssetClass.INDEX
                                    AssetClass.INDEX -> AssetClass.FOREX
                                    AssetClass.FOREX -> AssetClass.STOCK
                                    AssetClass.STOCK -> null
                                }
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = assetLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = if (assetFilter != null) palette.accent else palette.textSecondary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (isLoadingTickers) {
                        CircularProgressIndicator(modifier = Modifier.size(11.dp), strokeWidth = 1.5.dp, color = palette.accent)
                    }
                }

                val sortLabel = when (sortMode) {
                    WatchlistSortMode.SAVED_ORDER -> strings.sortOrderLabel
                    WatchlistSortMode.SYMBOL_AZ -> strings.sortSymbolLabel
                    WatchlistSortMode.CHANGE_DESC -> strings.sortChangeDescLabel
                    WatchlistSortMode.CHANGE_ASC -> strings.sortChangeAscLabel
                    WatchlistSortMode.VOLUME_DESC -> strings.sortVolumeDescLabel
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .testTag("watchlist_sort_chip")
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (sortMode != WatchlistSortMode.SAVED_ORDER) palette.accentDim else palette.card)
                        .border(1.dp, if (sortMode != WatchlistSortMode.SAVED_ORDER) palette.accent else palette.border, RoundedCornerShape(6.dp))
                        .clickable {
                            val entries = WatchlistSortMode.entries
                            sortMode = entries[(sortMode.ordinal + 1) % entries.size]
                        }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = iconPack.sort,
                        contentDescription = sortLabel,
                        tint = if (sortMode != WatchlistSortMode.SAVED_ORDER) palette.accent else palette.textSecondary,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = sortLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = if (sortMode != WatchlistSortMode.SAVED_ORDER) palette.accent else palette.textSecondary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(Modifier.height(6.dp))
            HorizontalDivider(color = palette.border)

            LazyColumn(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .heightIn(min = 120.dp)
            ) {
                if (cleanCustomCandidate.isNotBlank() && !hasExactCandidateMatch) {
                    item(key = "quick_add_custom") {
                        val targetShort = ProviderCatalog.shortNameFor(effectiveTargetProvider, customProviders)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 6.dp, bottom = 4.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.accentDim.copy(alpha = 0.5f))
                                .border(1.dp, palette.accent.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                                .testTag("inline_add_custom_symbol_button")
                                .clickable {
                                    onAddCustomSymbol(effectiveTargetProvider, cleanCustomCandidate)
                                    query = ""
                                    onDismiss()
                                }
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                Icon(iconPack.add, contentDescription = strings.add, tint = palette.accent, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "${strings.addCustomSymbol}: $cleanCustomCandidate",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = palette.accent,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (allProviderSpecs.size > 1 && filterMode !is WatchlistFilterMode.Provider) {
                                Box(
                                    modifier = Modifier
                                        .testTag("cycle_inline_provider_chip")
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(palette.surface)
                                        .border(1.dp, palette.accent.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                                        .clickable {
                                            val curIdx = allProviderSpecs.indexOfFirst { it.providerId == customTargetProviderId }
                                            val nextIdx = (curIdx + 1) % allProviderSpecs.size
                                            customTargetProviderId = allProviderSpecs[nextIdx].providerId
                                        }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(targetShort, style = MaterialTheme.typography.labelSmall, color = palette.accent, fontWeight = FontWeight.Bold)
                                }
                            } else {
                                Text(
                                    text = targetShort,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textPrimary,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(palette.surface)
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                if (filtered.isNotEmpty()) {
                    item(key = "watchlist_saved_header") {
                        Text(
                            text = "${strings.watchlistSavedSection} (${filtered.size})",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.accent,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .padding(top = 6.dp, bottom = 2.dp, start = 4.dp)
                                .testTag("watchlist_saved_section_header")
                        )
                    }
                }

                items(filtered, key = { "${it.exchange}_${it.symbol}" }) { item ->
                    val shortName = ProviderCatalog.shortNameFor(item.exchange, customProviders)
                    val isSelected = item.exchange == targetProviderId && item.symbol.equals(targetSymbol, ignoreCase = true)
                    val quote = tickerQuotes[SymbolCatalogService.tickerKey(item.exchange, item.symbol)]
                    val assetCls = runCatching { AssetClass.valueOf(item.assetClass) }.getOrDefault(AssetClass.CRYPTO)
                    val (tagLabel, tagColor) = assetClassBadge(assetCls, strings, palette)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("watchlist_item_${item.exchange}_${item.symbol}")
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isSelected) palette.accentDim else Color.Transparent)
                            .clickable {
                                onSelectMarket(item.exchange, item.symbol)
                                onDismiss()
                            }
                            .padding(horizontal = 4.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { onToggleFavorite(item) },
                            modifier = Modifier.minimumInteractiveComponentSize().size(32.dp)
                        ) {
                            Icon(
                                imageVector = if (item.isFavorite) iconPack.starFilled else iconPack.starOutline,
                                contentDescription = "Toggle favorite",
                                tint = if (item.isFavorite) palette.accent else palette.textMuted,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        SymbolIconBadge(
                            symbol = item.symbol,
                            assetClass = assetCls,
                            size = 28.dp,
                            accentFallback = palette.accent
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    item.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = shortName,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                    color = palette.textSecondary,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(palette.card)
                                        .padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                            Text(
                                item.description,
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                color = palette.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (quote != null) {
                            val chgColor = if (quote.change24hPct >= 0.0) palette.bull else palette.bear
                            val sign = if (quote.change24hPct >= 0.0) "+" else ""
                            Column(
                                horizontalAlignment = Alignment.End,
                                modifier = Modifier.padding(end = 6.dp)
                            ) {
                                Text(
                                    text = PineTechnicalLib.formatPrice(quote.lastPrice, item.minTick),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = formatNetPriceChange(quote, item.minTick),
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                        color = chgColor
                                    )
                                    Text(
                                        text = "$sign${"%.2f".format(Locale.US, quote.change24hPct)}%",
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                                        color = chgColor,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(chgColor.copy(alpha = 0.14f))
                                            .padding(horizontal = 4.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .padding(end = 4.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .border(1.dp, tagColor.copy(alpha = 0.5f), RoundedCornerShape(5.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(tagLabel, style = MaterialTheme.typography.labelSmall, color = tagColor)
                            }
                        }
                        if (watchlistGroups.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    pendingListTarget = PendingListTarget(
                                        providerId = item.exchange,
                                        symbol = item.symbol,
                                        displayName = item.displayName,
                                        description = item.description,
                                        assetClass = assetCls,
                                        minTick = item.minTick
                                    )
                                },
                                modifier = Modifier
                                    .size(32.dp)
                                    .testTag("add_to_list_${item.exchange}_${item.symbol}")
                            ) {
                                Icon(
                                    imageVector = iconPack.playlistAdd,
                                    contentDescription = strings.addedToWatchlistShort,
                                    tint = palette.accent,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                        if (watchlist.size > 1) {
                            IconButton(
                                onClick = { onDeleteSymbol(item) },
                                modifier = Modifier
                                    .size(32.dp)
                                    .testTag("delete_watchlist_${item.exchange}_${item.symbol}")
                            ) {
                                Icon(
                                    imageVector = iconPack.delete,
                                    contentDescription = strings.deleteSymbol,
                                    tint = palette.textMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = palette.border.copy(alpha = 0.4f))
                }

                if (filteredRemote.isNotEmpty()) {
                    item(key = "watchlist_catalog_header") {
                        Text(
                            text = "${strings.watchlistCatalogSection} (${filteredRemote.size})",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textSecondary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .padding(top = 8.dp, bottom = 2.dp, start = 4.dp)
                                .testTag("watchlist_catalog_section_header")
                        )
                    }
                }

                items(filteredRemote, key = { "remote_${it.providerId}_${it.symbol}" }) { entry ->
                    val quote = tickerQuotes[SymbolCatalogService.tickerKey(entry.providerId, entry.symbol)]
                    val (tagLabel, tagColor) = assetClassBadge(entry.assetClass, strings, palette)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("remote_catalog_item_${entry.providerId}_${entry.symbol}")
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                onSelectRemoteSymbol(entry)
                                onDismiss()
                            }
                            .padding(horizontal = 6.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = iconPack.add,
                            contentDescription = strings.add,
                            tint = palette.accent,
                            modifier = Modifier.size(16.dp).padding(start = 1.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        SymbolIconBadge(
                            symbol = entry.symbol,
                            assetClass = entry.assetClass,
                            size = 26.dp,
                            accentFallback = palette.accent
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    entry.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = entry.providerShortName,
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                    color = palette.textSecondary,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(palette.card)
                                        .padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                            Text(
                                entry.description,
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                color = palette.textMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (quote != null) {
                            val chgColor = if (quote.change24hPct >= 0.0) palette.bull else palette.bear
                            val sign = if (quote.change24hPct >= 0.0) "+" else ""
                            Column(
                                horizontalAlignment = Alignment.End,
                                modifier = Modifier.padding(end = 4.dp)
                            ) {
                                Text(
                                    text = PineTechnicalLib.formatPrice(quote.lastPrice, entry.minTick),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.textPrimary,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                                Text(
                                    text = "$sign${"%.2f".format(Locale.US, quote.change24hPct)}%",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold),
                                    color = chgColor,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(chgColor.copy(alpha = 0.14f))
                                        .padding(horizontal = 4.dp, vertical = 1.dp)
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .padding(end = 4.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .border(1.dp, tagColor.copy(alpha = 0.5f), RoundedCornerShape(5.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(tagLabel, style = MaterialTheme.typography.labelSmall, color = tagColor)
                            }
                        }
                        if (watchlistGroups.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    pendingListTarget = PendingListTarget(
                                        providerId = entry.providerId,
                                        symbol = entry.symbol,
                                        displayName = entry.displayName,
                                        description = entry.description,
                                        assetClass = entry.assetClass,
                                        minTick = entry.minTick
                                    )
                                },
                                modifier = Modifier
                                    .size(32.dp)
                                    .testTag("add_remote_to_list_${entry.providerId}_${entry.symbol}")
                            ) {
                                Icon(
                                    imageVector = iconPack.playlistAdd,
                                    contentDescription = strings.addedToWatchlistShort,
                                    tint = palette.accent,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = palette.border.copy(alpha = 0.25f))
                }
            }
            }
        }
    }

    if (embeddedMode) {
        Box(modifier = Modifier.fillMaxWidth().testTag("symbol_search_sheet")) {
            searchBody()
        }
    } else {
        Surface(
            color = palette.surface,
            shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .heightIn(max = 650.dp)
                .testTag("symbol_search_sheet")
        ) {
            searchBody()
        }
    }

    pendingListTarget?.let { target ->
        var sectionDraft by remember(target) { mutableStateOf("") }
        val existingSections = remember(watchlistGroupItems) {
            watchlistGroupItems
                .mapNotNull { it.sectionName.trim().takeIf(String::isNotEmpty) }
                .distinct()
        }
        AlertDialog(
            onDismissRequest = { pendingListTarget = null },
            containerColor = palette.surface,
            title = {
                Text(
                    text = "${strings.watchlistExplorerAddTitle} · ${target.displayName}",
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.textPrimary
                )
            },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.testTag("watchlist_group_picker_dialog")
                ) {
                    OutlinedTextField(
                        value = sectionDraft,
                        onValueChange = { sectionDraft = it },
                        label = { Text(strings.watchlistExplorerSectionOptional, style = MaterialTheme.typography.labelSmall) },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = palette.accent,
                            unfocusedBorderColor = palette.border,
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("pick_watchlist_section_input")
                    )
                    if (existingSections.isNotEmpty()) {
                        @OptIn(ExperimentalLayoutApi::class)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            existingSections.forEach { sec ->
                                val isChosen = sectionDraft.equals(sec, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(6.dp))
                                        .background(if (isChosen) palette.accentDim else palette.card)
                                        .border(1.dp, if (isChosen) palette.accent else palette.border, RoundedCornerShape(6.dp))
                                        .clickable { sectionDraft = if (isChosen) "" else sec }
                                        .padding(horizontal = 8.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        text = sec,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isChosen) palette.accent else palette.textSecondary,
                                        fontWeight = if (isChosen) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                    watchlistGroups.forEach { grp ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("pick_watchlist_group_${grp.id}")
                                .clip(RoundedCornerShape(8.dp))
                                .background(palette.card)
                                .border(1.dp, Color(grp.colorHex).copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                                .clickable {
                                    val cleanSec = sectionDraft.trim()
                                    if (onAddSymbolToGroupInSection != null) {
                                        onAddSymbolToGroupInSection(
                                            grp.id,
                                            target.providerId,
                                            target.symbol,
                                            target.displayName,
                                            target.description,
                                            target.assetClass,
                                            target.minTick,
                                            cleanSec
                                        )
                                    } else {
                                        onAddSymbolToGroup(
                                            grp.id,
                                            target.providerId,
                                            target.symbol,
                                            target.displayName,
                                            target.description,
                                            target.assetClass,
                                            target.minTick
                                        )
                                    }
                                    pendingListTarget = null
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(Color(grp.colorHex))
                            )
                            Text(
                                text = grp.name,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textPrimary,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = iconPack.add,
                                contentDescription = strings.add,
                                tint = Color(grp.colorHex),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { pendingListTarget = null }) {
                    Text(strings.cancelLabel, color = palette.textSecondary)
                }
            }
        )
    }
}
