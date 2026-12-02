package com.example.ui.components

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.ApiConnectionEntity
import com.example.data.local.CustomProviderEntity
import com.example.data.local.WatchlistEntity
import com.example.data.network.ProviderCatalog
import com.example.data.network.RemoteSymbolEntry
import com.example.data.network.SymbolCatalogService
import com.example.i18n.LocalStrings
import com.example.model.AssetClass
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.LocalDegenColors
import com.example.ui.theme.TimeoutYellow

sealed interface WatchlistFilterMode {
    data object All : WatchlistFilterMode
    data object Favorites : WatchlistFilterMode
    data class Provider(val providerId: String) : WatchlistFilterMode
}

@Composable
fun WatchlistSheet(
    watchlist: List<WatchlistEntity>,
    customProviders: List<CustomProviderEntity>,
    apiConnections: List<ApiConnectionEntity> = emptyList(),
    remoteCatalog: List<RemoteSymbolEntry> = emptyList(),
    isLoadingCatalog: Boolean = false,
    hiddenProviderIds: Set<String> = emptySet(),
    activeProviderId: String,
    activeSymbol: String,
    onSelectMarket: (providerId: String, symbol: String) -> Unit,
    onToggleFavorite: (WatchlistEntity) -> Unit,
    onAddCustomSymbol: (providerId: String, symbol: String) -> Unit,
    onSelectRemoteSymbol: (RemoteSymbolEntry) -> Unit = { onAddCustomSymbol(it.providerId, it.symbol) },
    onRefreshCatalog: () -> Unit = {},
    onOpenBrokersHub: () -> Unit,
    onDismiss: () -> Unit,
    onDeleteSymbol: (WatchlistEntity) -> Unit = {}
) {
    BackHandler { onDismiss() }
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current

    val enabledProviderIds = remember(apiConnections, customProviders, hiddenProviderIds, activeProviderId) {
        val candidateIds = (ProviderCatalog.builtInProviders.map { it.providerId } +
            customProviders.map { it.providerId }).toSet()
        candidateIds.filterTo(LinkedHashSet()) { pid ->
            ProviderCatalog.isProviderEnabledForSearch(
                providerId = pid,
                apiConnections = apiConnections,
                customProviders = customProviders,
                hiddenProviderIds = hiddenProviderIds,
                activeProviderId = activeProviderId
            )
        }
    }

    val allProviderSpecs = remember(customProviders, enabledProviderIds) {
        (ProviderCatalog.builtInProviders + customProviders.mapNotNull {
            ProviderCatalog.findSpec(it.providerId, customProviders)
        }).filter { it.providerId in enabledProviderIds }
    }

    var query by remember { mutableStateOf("") }
    // Single mutually-exclusive filter state: Favorites OR All OR a single Provider.
    var filterMode by remember(enabledProviderIds) { mutableStateOf<WatchlistFilterMode>(WatchlistFilterMode.All) }
    var customTargetProviderId by remember(activeProviderId, allProviderSpecs) {
        mutableStateOf(
            if (activeProviderId in enabledProviderIds) activeProviderId
            else allProviderSpecs.firstOrNull()?.providerId ?: activeProviderId
        )
    }

    val effectiveTargetProvider = when (val mode = filterMode) {
        is WatchlistFilterMode.Provider -> mode.providerId
        else -> customTargetProviderId
    }

    val filtered = remember(watchlist, query, filterMode, enabledProviderIds, customProviders) {
        val q = query.trim()
        val matching = watchlist.filter { item ->
            val visibleProvider = item.exchange in enabledProviderIds
            val matchFilter = when (val mode = filterMode) {
                WatchlistFilterMode.All -> true
                WatchlistFilterMode.Favorites -> item.isFavorite
                is WatchlistFilterMode.Provider -> item.exchange == mode.providerId
            }
            val shortName = ProviderCatalog.shortNameFor(item.exchange, customProviders)
            val matchQ = SymbolCatalogService.matchesMarketQuery(
                query = q,
                symbol = item.symbol,
                displayName = item.displayName,
                description = item.description,
                providerShortName = shortName
            )
            visibleProvider && matchFilter && matchQ
        }
        if (q.isEmpty()) matching
        else {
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
    }

    val filteredRemote = remember(remoteCatalog, watchlist, query, filterMode, enabledProviderIds) {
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
            val ordered = if (qUpper.isNotEmpty()) {
                matched.sortedWith(
                    compareBy<RemoteSymbolEntry>(
                        { if (it.symbol.uppercase().startsWith(qUpper) || it.baseAsset.uppercase().startsWith(qUpper)) 0 else 1 },
                        { if (it.quoteAsset == "USDT" || it.quoteAsset == "USD") 0 else 1 },
                        { it.symbol }
                    )
                )
            } else matched
            if (ordered.size > limit) ordered.subList(0, limit) else ordered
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

    Surface(
        color = palette.surface,
        shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .heightIn(max = 630.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(strings.marketsTitle, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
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
                    Text(strings.searchActiveApisSub, style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onRefreshCatalog,
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("refresh_catalog_button")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = strings.searchRefreshLabel, tint = palette.textSecondary, modifier = Modifier.size(18.dp))
                    }
                    FilterChip(
                        selected = false,
                        onClick = {
                            onDismiss()
                            onOpenBrokersHub()
                        },
                        leadingIcon = { Icon(Icons.Default.Key, contentDescription = null, tint = palette.accent, modifier = Modifier.size(14.dp)) },
                        label = { Text("+ API / Broker", color = palette.accent) }
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.minimumInteractiveComponentSize().testTag("close_watchlist_button")
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Close", tint = palette.textSecondary)
                    }
                }
            }

            // Single unified search bar (filters saved + catalog + inline quick-add if custom symbol)
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(strings.searchSymbolHint, style = MaterialTheme.typography.bodyMedium, color = palette.textMuted) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = palette.textSecondary) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear", tint = palette.textSecondary, modifier = Modifier.size(18.dp))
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

            Spacer(Modifier.height(8.dp))

            // Mutually-exclusive single-selection filter strip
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
                    leadingIcon = { Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(16.dp)) },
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

            Spacer(Modifier.height(8.dp))
            HorizontalDivider(color = palette.border)

            LazyColumn(modifier = Modifier.weight(1f, fill = false)) {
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
                                Icon(Icons.Default.Add, contentDescription = strings.add, tint = palette.accent, modifier = Modifier.size(18.dp))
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

                items(filtered, key = { "${it.exchange}_${it.symbol}" }) { item ->
                    val shortName = ProviderCatalog.shortNameFor(item.exchange, customProviders)
                    val isSelected = item.exchange == activeProviderId && item.symbol == activeSymbol
                    val assetCls = runCatching { AssetClass.valueOf(item.assetClass) }.getOrDefault(AssetClass.CRYPTO)
                    val (tagLabel, tagColor) = when (assetCls) {
                        AssetClass.CRYPTO -> strings.assetCrypto to palette.accent
                        AssetClass.GOLD -> strings.assetGold to TimeoutYellow
                        AssetClass.INDEX -> strings.assetIndex to InfoBlue
                        AssetClass.STOCK -> strings.assetStock to InfoBlue
                    }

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
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { onToggleFavorite(item) },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = if (item.isFavorite) Icons.Default.Star else Icons.Outlined.StarBorder,
                                contentDescription = "Toggle favorite",
                                tint = if (item.isFavorite) palette.accent else palette.textMuted
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(item.displayName, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = shortName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(palette.card)
                                        .padding(horizontal = 5.dp, vertical = 2.dp)
                                )
                            }
                            Text(item.description, style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .border(1.dp, tagColor.copy(alpha = 0.5f), RoundedCornerShape(5.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(tagLabel, style = MaterialTheme.typography.labelSmall, color = tagColor)
                        }
                        if (watchlist.size > 1) {
                            IconButton(
                                onClick = { onDeleteSymbol(item) },
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("delete_watchlist_${item.exchange}_${item.symbol}")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = strings.deleteSymbol,
                                    tint = palette.textMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = palette.border.copy(alpha = 0.4f))
                }

                items(filteredRemote, key = { "remote_${it.providerId}_${it.symbol}" }) { entry ->
                    val (tagLabel, tagColor) = when (entry.assetClass) {
                        AssetClass.CRYPTO -> strings.assetCrypto to palette.accent
                        AssetClass.GOLD -> strings.assetGold to TimeoutYellow
                        AssetClass.INDEX -> strings.assetIndex to InfoBlue
                        AssetClass.STOCK -> strings.assetStock to InfoBlue
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("remote_catalog_item_${entry.providerId}_${entry.symbol}")
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                onSelectRemoteSymbol(entry)
                                onDismiss()
                            }
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = strings.add,
                            tint = palette.accent,
                            modifier = Modifier.size(20.dp).padding(start = 2.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(entry.displayName, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = entry.providerShortName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.textSecondary,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(palette.card)
                                        .padding(horizontal = 5.dp, vertical = 2.dp)
                                )
                            }
                            Text(entry.description, style = MaterialTheme.typography.bodySmall, color = palette.textMuted)
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .border(1.dp, tagColor.copy(alpha = 0.5f), RoundedCornerShape(5.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(tagLabel, style = MaterialTheme.typography.labelSmall, color = tagColor)
                        }
                    }
                    HorizontalDivider(color = palette.border.copy(alpha = 0.25f))
                }
            }
        }
    }
}
