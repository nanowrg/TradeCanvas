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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.ApiConnectionEntity
import com.example.data.local.CustomProviderEntity
import com.example.data.network.AuthTestResult
import com.example.data.network.ProviderCatalog
import com.example.data.network.ProviderCategory
import com.example.data.network.ProviderSpec
import com.example.data.security.LocalCredentialCrypto
import com.example.data.security.UrlSecurityValidator
import com.example.i18n.AppLanguage
import com.example.i18n.LocalStrings
import com.example.model.AssetClass
import com.example.ui.theme.InfoBlue
import com.example.ui.theme.LocalDegenColors
import com.example.ui.theme.WarnOrange
import java.util.UUID

@Composable
fun BrokerConnectionsSheet(
    connections: List<ApiConnectionEntity>,
    customProviders: List<CustomProviderEntity>,
    isTestingConnection: Boolean,
    lastTestResult: AuthTestResult?,
    onSaveCredentials: (providerId: String, creds: Map<String, String>, env: String) -> Unit,
    onTestCredentials: (providerId: String, creds: Map<String, String>, env: String, customSpec: CustomProviderEntity?) -> Unit,
    onDeleteCredentials: (providerId: String) -> Unit,
    onSaveCustomProvider: (CustomProviderEntity, Map<String, String>) -> Unit,
    onDeleteCustomProvider: (providerId: String) -> Unit,
    onOpenProviderSymbol: (providerId: String, symbol: String) -> Unit,
    onDismiss: () -> Unit,
    onEnablePublicProvider: (providerId: String) -> Unit = {}
) {
    BackHandler { onDismiss() }
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current
    var activeTab by remember { mutableIntStateOf(0) } // 0 = Built-in Exchanges/Brokers, 1 = Custom API Engine
    var editingProvider by remember { mutableStateOf<ProviderSpec?>(null) }
    var categoryFilter by remember { mutableStateOf<ProviderCategory?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var configuredOnly by remember { mutableStateOf(false) }

    val allSpecs = remember(customProviders) {
        ProviderCatalog.builtInProviders + customProviders.mapNotNull {
            ProviderCatalog.findSpec(it.providerId, customProviders)
        }
    }
    val connMap = remember(connections) { connections.associateBy { it.providerId } }

    Surface(
        color = palette.surface,
        shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .heightIn(max = 650.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (editingProvider != null) {
                        IconButton(onClick = { editingProvider = null }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = palette.accent)
                        }
                    }
                    Text(
                        text = editingProvider?.displayName ?: strings.brokersHubTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary
                    )
                }
                IconButton(onClick = onDismiss, modifier = Modifier.testTag("close_brokers_button")) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = palette.textSecondary)
                }
            }

            if (editingProvider == null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(0 to strings.tabExchangesBrokers, 1 to strings.tabCustomApiEngine).forEach { (idx, title) ->
                        val sel = activeTab == idx
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("brokers_tab_$idx")
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (sel) palette.accentDim else palette.card)
                                .border(1.dp, if (sel) palette.accent else palette.border, RoundedCornerShape(8.dp))
                                .clickable { activeTab = idx }
                                .padding(vertical = 8.dp)
                        ) {
                            Text(title, style = MaterialTheme.typography.labelMedium, color = if (sel) palette.accent else palette.textSecondary, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }

            val currentEditing = editingProvider
            if (currentEditing != null) {
                val existingConn = connMap[currentEditing.providerId]
                val customSpec = customProviders.firstOrNull { it.providerId == currentEditing.providerId }
                ProviderCredentialEditor(
                    spec = currentEditing,
                    existingConn = existingConn,
                    customSpec = customSpec,
                    isTesting = isTestingConnection,
                    lastTestResult = lastTestResult,
                    onSave = { creds, env -> onSaveCredentials(currentEditing.providerId, creds, env) },
                    onTest = { creds, env -> onTestCredentials(currentEditing.providerId, creds, env, customSpec) },
                    onDeleteCreds = { onDeleteCredentials(currentEditing.providerId) },
                    onDeleteCustom = customSpec?.let {
                        {
                            onDeleteCustomProvider(it.providerId)
                            editingProvider = null
                        }
                    },
                    onOpenSymbol = { sym ->
                        onOpenProviderSymbol(currentEditing.providerId, sym)
                        onDismiss()
                    },
                    onEnablePublic = { onEnablePublicProvider(currentEditing.providerId) },
                    modifier = Modifier.weight(1f, fill = false)
                )
            } else if (activeTab == 0) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(strings.brokersSearchHint, style = MaterialTheme.typography.bodySmall, color = palette.textMuted) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = palette.textSecondary, modifier = Modifier.size(18.dp)) },
                    trailingIcon = if (searchQuery.isNotBlank()) {
                        {
                            IconButton(onClick = { searchQuery = "" }, modifier = Modifier.testTag("brokers_search_clear")) {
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
                        .testTag("brokers_search_input")
                )

                Spacer(Modifier.height(6.dp))

                // Category & Configured filter chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = categoryFilter == null && !configuredOnly,
                        onClick = {
                            categoryFilter = null
                            configuredOnly = false
                        },
                        label = { Text(strings.allExchanges) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = palette.accentDim, selectedLabelColor = palette.accent)
                    )
                    FilterChip(
                        selected = configuredOnly,
                        onClick = { configuredOnly = !configuredOnly },
                        label = { Text(strings.brokersConfiguredOnly) },
                        modifier = Modifier.testTag("brokers_configured_only_chip"),
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = palette.accentDim, selectedLabelColor = palette.accent)
                    )
                    listOf(
                        ProviderCategory.CRYPTO_EXCHANGE to "Crypto",
                        ProviderCategory.BROKER_INDICES to "Brokers / Índices",
                        ProviderCategory.MARKET_DATA_API to "Free APIs",
                        ProviderCategory.CUSTOM to "Custom"
                    ).forEach { (cat, label) ->
                        FilterChip(
                            selected = categoryFilter == cat,
                            onClick = { categoryFilter = if (categoryFilter == cat) null else cat },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = palette.accentDim, selectedLabelColor = palette.accent)
                        )
                    }
                }

                Spacer(Modifier.height(8.dp))

                val q = searchQuery.trim()
                val shown = allSpecs.filter { spec ->
                    val catOk = categoryFilter == null || spec.category == categoryFilter
                    val conn = connMap[spec.providerId]
                    val hasCreds = conn != null && conn.encryptedPayload.isNotBlank()
                    val confOk = !configuredOnly || hasCreds
                    val qOk = q.isBlank() ||
                        spec.displayName.contains(q, ignoreCase = true) ||
                        spec.providerId.contains(q, ignoreCase = true) ||
                        spec.authDescriptionEs.contains(q, ignoreCase = true) ||
                        spec.authDescriptionEn.contains(q, ignoreCase = true)
                    catOk && confOk && qOk
                }
                if (shown.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("brokers_empty_state")
                            .clip(RoundedCornerShape(10.dp))
                            .background(palette.card)
                            .border(1.dp, palette.border, RoundedCornerShape(10.dp))
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(strings.brokersNoMatchesHint, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                    }
                } else {
                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false).testTag("brokers_list"),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(shown, key = { it.providerId }) { spec ->
                        val conn = connMap[spec.providerId]
                        val hasCreds = conn != null && conn.encryptedPayload.isNotBlank()
                        val (badgeText, badgeCol) = when {
                            conn?.lastTestStatus == "OK" -> "OK" to palette.bull
                            conn?.lastTestStatus == "ERROR" -> "ERR" to palette.bear
                            hasCreds -> strings.connectedBadge to palette.accent
                            spec.hasPublicCandlesWithoutKey -> strings.publicOnlyBadge to InfoBlue
                            else -> strings.keyRequiredBadge to WarnOrange
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("provider_row_${spec.providerId}")
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.card)
                                .border(1.dp, if (hasCreds) palette.accent.copy(alpha = 0.4f) else palette.border, RoundedCornerShape(10.dp))
                                .clickable { editingProvider = spec }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (conn?.lastTestStatus == "OK") Icons.Default.CheckCircle else Icons.Default.Key,
                                contentDescription = null,
                                tint = badgeCol,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(spec.displayName, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                                val sub = conn?.accountSummary?.takeIf { it.isNotBlank() }
                                    ?: if (strings.language == AppLanguage.ES) spec.authDescriptionEs else spec.authDescriptionEn
                                Text(sub, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary, maxLines = 2)
                            }
                            Spacer(Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(badgeCol.copy(alpha = 0.14f))
                                    .border(1.dp, badgeCol.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 7.dp, vertical = 3.dp)
                            ) {
                                Text(badgeText, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = badgeCol, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                }
            } else {
                CustomApiBuilderTab(
                    isTesting = isTestingConnection,
                    lastTestResult = lastTestResult,
                    onTestCustom = { spec, creds ->
                        onTestCredentials(spec.providerId, creds, "LIVE", spec)
                    },
                    onSaveCustom = { spec, creds ->
                        onSaveCustomProvider(spec, creds)
                        activeTab = 0
                    },
                    modifier = Modifier.weight(1f, fill = false)
                )
            }
        }
    }
}

@Composable
private fun ProviderCredentialEditor(
    spec: ProviderSpec,
    existingConn: ApiConnectionEntity?,
    customSpec: CustomProviderEntity?,
    isTesting: Boolean,
    lastTestResult: AuthTestResult?,
    onSave: (Map<String, String>, String) -> Unit,
    onTest: (Map<String, String>, String) -> Unit,
    onDeleteCreds: () -> Unit,
    onDeleteCustom: (() -> Unit)?,
    onOpenSymbol: (String) -> Unit,
    onEnablePublic: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current
    val initialDecrypted = remember(existingConn) {
        existingConn?.encryptedPayload?.let { LocalCredentialCrypto.decryptMap(it) }.orEmpty()
    }
    val fieldValues = remember(spec.providerId, existingConn) {
        mutableStateMapOf<String, String>().apply {
            spec.credentialFields.forEach { f ->
                this[f.key] = initialDecrypted[f.key].orEmpty()
            }
        }
    }
    val revealMap = remember(spec.providerId) { mutableStateMapOf<String, Boolean>() }
    var env by remember(existingConn) { mutableStateOf(existingConn?.environment ?: "LIVE") }
    var quickSymbol by remember(spec.providerId) {
        mutableStateOf(spec.sampleSymbols.firstOrNull() ?: "BTCUSDT")
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = if (strings.language == AppLanguage.ES) spec.authDescriptionEs else spec.authDescriptionEn,
            style = MaterialTheme.typography.bodySmall,
            color = palette.textSecondary
        )

        if (spec.supportsDemoEnv) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("LIVE" to strings.environmentLive, "DEMO" to strings.environmentDemo).forEach { (code, lbl) ->
                    val sel = env == code
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (sel) palette.accentDim else palette.card)
                            .border(1.dp, if (sel) palette.accent else palette.border, RoundedCornerShape(8.dp))
                            .clickable { env = code }
                            .padding(vertical = 8.dp)
                    ) {
                        Text(lbl, style = MaterialTheme.typography.labelMedium, color = if (sel) palette.accent else palette.textSecondary)
                    }
                }
            }
        }

        spec.credentialFields.forEach { field ->
            val currentVal = fieldValues[field.key].orEmpty()
            val reveal = revealMap[field.key] ?: false
            val lbl = if (strings.language == AppLanguage.ES) field.labelEs else field.labelEn
            OutlinedTextField(
                value = currentVal,
                onValueChange = { fieldValues[field.key] = it },
                label = { Text(lbl) },
                placeholder = { Text(field.placeholder, color = palette.textMuted) },
                singleLine = true,
                visualTransformation = if (field.isSecret && !reveal) PasswordVisualTransformation() else VisualTransformation.None,
                trailingIcon = if (field.isSecret) {
                    {
                        IconButton(onClick = { revealMap[field.key] = !reveal }) {
                            Icon(
                                if (reveal) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = "Toggle visibility",
                                tint = palette.textSecondary
                            )
                        }
                    }
                } else null,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.accent,
                    unfocusedBorderColor = palette.border,
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("cred_field_${field.key}")
            )
        }

        if (lastTestResult != null) {
            val col = if (lastTestResult.success) palette.bull else palette.bear
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(col.copy(alpha = 0.12f))
                    .border(1.dp, col, RoundedCornerShape(8.dp))
                    .padding(10.dp)
            ) {
                Text("${lastTestResult.statusCode}: ${lastTestResult.message}", style = MaterialTheme.typography.labelMedium, color = col, fontWeight = FontWeight.Bold)
                if (lastTestResult.accountSummary.isNotBlank()) {
                    Text(lastTestResult.accountSummary, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
                }
            }
        } else if (existingConn != null && existingConn.lastTestMessage.isNotBlank()) {
            val col = if (existingConn.lastTestStatus == "OK") palette.bull else WarnOrange
            Text("${existingConn.lastTestStatus}: ${existingConn.lastTestMessage}", style = MaterialTheme.typography.labelSmall, color = col)
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { onTest(fieldValues.toMap(), env) },
                enabled = !isTesting,
                modifier = Modifier.weight(1f).testTag("test_connection_button")
            ) {
                Text(if (isTesting) "..." else strings.testConnectionBtn, color = InfoBlue, fontWeight = FontWeight.Bold)
            }
            if (spec.credentialFields.isNotEmpty()) {
                Button(
                    onClick = { onSave(fieldValues.toMap(), env) },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                    modifier = Modifier.weight(1f).testTag("save_credentials_button")
                ) {
                    Text(strings.saveCredentialsBtn, fontWeight = FontWeight.Bold)
                }
            }
        }

        if (spec.hasPublicCandlesWithoutKey && spec.providerId !in ProviderCatalog.DEFAULT_PUBLIC_SEARCH_PROVIDERS) {
            val isPublicMode = existingConn != null && existingConn.enabled && existingConn.encryptedPayload.isNotBlank() &&
                initialDecrypted["mode"] == "PUBLIC"
            if (isPublicMode) {
                OutlinedButton(
                    onClick = onDeleteCreds,
                    modifier = Modifier.fillMaxWidth().testTag("disable_public_api_button")
                ) {
                    Text(strings.disablePublicApiBtn, color = WarnOrange, fontWeight = FontWeight.Bold)
                }
            } else if (existingConn == null || existingConn.encryptedPayload.isBlank()) {
                Button(
                    onClick = onEnablePublic,
                    colors = ButtonDefaults.buttonColors(containerColor = InfoBlue.copy(alpha = 0.16f), contentColor = InfoBlue),
                    modifier = Modifier.fillMaxWidth().testTag("enable_public_api_button")
                ) {
                    Text(strings.enablePublicApiBtn, fontWeight = FontWeight.Bold)
                }
            }
        }

        if (existingConn != null && existingConn.encryptedPayload.isNotBlank()) {
            OutlinedButton(
                onClick = onDeleteCreds,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Delete, contentDescription = null, tint = palette.bear, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.deleteCredentialsBtn, color = palette.bear)
            }
        }

        HorizontalDivider(color = palette.border)

        // Quick launch symbol on chart from this provider
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = quickSymbol,
                onValueChange = { quickSymbol = it },
                label = { Text(strings.symbolPlaceholder) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = palette.accent,
                    unfocusedBorderColor = palette.border,
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary
                ),
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = { if (quickSymbol.isNotBlank()) onOpenSymbol(quickSymbol.trim()) },
                colors = ButtonDefaults.buttonColors(containerColor = palette.card, contentColor = palette.accent)
            ) {
                Text(strings.addSymbolFromProvider)
            }
        }

        if (customSpec != null && onDeleteCustom != null) {
            OutlinedButton(onClick = onDeleteCustom, modifier = Modifier.fillMaxWidth()) {
                Text("Eliminar proveedor personalizado", color = palette.bear)
            }
        }
    }
}

@Composable
private fun CustomApiBuilderTab(
    isTesting: Boolean,
    lastTestResult: AuthTestResult?,
    onTestCustom: (CustomProviderEntity, Map<String, String>) -> Unit,
    onSaveCustom: (CustomProviderEntity, Map<String, String>) -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalStrings.current
    val palette = LocalDegenColors.current
    var name by remember { mutableStateOf("") }
    var shortName by remember { mutableStateOf("") }
    var assetClass by remember { mutableStateOf(AssetClass.CRYPTO.name) }
    var baseUrl by remember { mutableStateOf("https://") }
    var candlesPath by remember { mutableStateOf("/api/v3/klines?symbol={symbol}&interval={interval}&limit={limit}") }
    var authMode by remember { mutableStateOf("NONE") }
    var authParamName by remember { mutableStateOf("apikey") }
    var apiKeyVal by remember { mutableStateOf("") }
    var apiSecretVal by remember { mutableStateOf("") }
    var dataArrayPath by remember { mutableStateOf("data") }
    var tsField by remember { mutableStateOf("0") }
    var openField by remember { mutableStateOf("1") }
    var highField by remember { mutableStateOf("2") }
    var lowField by remember { mutableStateOf("3") }
    var closeField by remember { mutableStateOf("4") }
    var volField by remember { mutableStateOf("5") }
    var tsUnit by remember { mutableStateOf("MS") }
    var tf1m by remember { mutableStateOf("1m") }
    var tf5m by remember { mutableStateOf("5m") }
    var tf15m by remember { mutableStateOf("15m") }
    var tf1h by remember { mutableStateOf("1h") }
    var tf4h by remember { mutableStateOf("4h") }
    var tf1d by remember { mutableStateOf("1d") }
    var validationError by remember { mutableStateOf<String?>(null) }

    fun buildEntity(): CustomProviderEntity {
        val safeShort = shortName.ifBlank { name.take(10) }.ifBlank { "Custom" }
        return CustomProviderEntity(
            providerId = "CUSTOM_${UUID.randomUUID().toString().take(8).uppercase()}",
            name = name.ifBlank { safeShort },
            shortName = safeShort,
            defaultAssetClass = assetClass,
            baseUrl = baseUrl.trim(),
            candlesPath = candlesPath.trim(),
            authMode = authMode,
            authParamName = authParamName.trim(),
            tf1m = tf1m.trim(),
            tf5m = tf5m.trim(),
            tf15m = tf15m.trim(),
            tf1h = tf1h.trim(),
            tf4h = tf4h.trim(),
            tf1d = tf1d.trim(),
            dataArrayPath = dataArrayPath.trim(),
            timestampField = tsField.trim(),
            openField = openField.trim(),
            highField = highField.trim(),
            lowField = lowField.trim(),
            closeField = closeField.trim(),
            volumeField = volField.trim(),
            timestampUnit = tsUnit,
            wsUrl = "",
            createdAtMs = System.currentTimeMillis()
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Quick Free API Templates
        Text(strings.customApiQuickTemplate, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = false,
                onClick = {
                    name = "Binance Spot Free"
                    shortName = "BinanceSpot"
                    assetClass = AssetClass.CRYPTO.name
                    baseUrl = "https://api.binance.com"
                    candlesPath = "/api/v3/klines?symbol={symbol}&interval={interval}&limit={limit}"
                    authMode = "NONE"
                    dataArrayPath = ""
                    tsField = "0"; openField = "1"; highField = "2"; lowField = "3"; closeField = "4"; volField = "5"
                    tsUnit = "MS"
                    tf1m = "1m"; tf5m = "5m"; tf15m = "15m"; tf1h = "1h"; tf4h = "4h"; tf1d = "1d"
                },
                label = { Text("Binance Spot") }
            )
            FilterChip(
                selected = false,
                onClick = {
                    name = "Coinbase Exchange Free"
                    shortName = "Coinbase"
                    assetClass = AssetClass.CRYPTO.name
                    baseUrl = "https://api.exchange.coinbase.com"
                    candlesPath = "/products/{symbol}/candles?granularity={interval}"
                    authMode = "NONE"
                    dataArrayPath = ""
                    tsField = "0"; lowField = "1"; highField = "2"; openField = "3"; closeField = "4"; volField = "5"
                    tsUnit = "SEC"
                    tf1m = "60"; tf5m = "300"; tf15m = "900"; tf1h = "3600"; tf4h = "14400"; tf1d = "86400"
                },
                label = { Text("Coinbase (BTC-USD)") }
            )
            FilterChip(
                selected = false,
                onClick = {
                    name = "Polygon / Massive Free"
                    shortName = "Polygon"
                    assetClass = AssetClass.INDEX.name
                    baseUrl = "https://api.polygon.io"
                    candlesPath = "/v2/aggs/ticker/{symbol}/range/1/{interval}/{startTime}/{endTime}?limit={limit}"
                    authMode = "QUERY_PARAM"
                    authParamName = "apiKey"
                    dataArrayPath = "results"
                    tsField = "t"; openField = "o"; highField = "h"; lowField = "l"; closeField = "c"; volField = "v"
                    tsUnit = "MS"
                    tf1m = "minute"; tf5m = "minute"; tf15m = "minute"; tf1h = "hour"; tf4h = "hour"; tf1d = "day"
                },
                label = { Text("Polygon.io") }
            )
        }

        val tfColors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = palette.accent,
            unfocusedBorderColor = palette.border,
            focusedTextColor = palette.textPrimary,
            unfocusedTextColor = palette.textPrimary
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(strings.customApiNameLabel) },
                singleLine = true,
                colors = tfColors,
                modifier = Modifier.weight(1.4f).testTag("custom_api_name_input")
            )
            OutlinedTextField(
                value = shortName,
                onValueChange = { shortName = it },
                label = { Text("Badge") },
                singleLine = true,
                colors = tfColors,
                modifier = Modifier.weight(0.8f)
            )
        }

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(AssetClass.CRYPTO, AssetClass.GOLD, AssetClass.INDEX, AssetClass.STOCK).forEach { cls ->
                val sel = assetClass == cls.name
                FilterChip(
                    selected = sel,
                    onClick = { assetClass = cls.name },
                    label = { Text(cls.name) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = palette.accentDim, selectedLabelColor = palette.accent)
                )
            }
        }

        OutlinedTextField(
            value = baseUrl,
            onValueChange = { baseUrl = it; validationError = null },
            label = { Text(strings.customApiBaseUrlLabel) },
            singleLine = true,
            colors = tfColors,
            modifier = Modifier.fillMaxWidth().testTag("custom_api_baseurl_input")
        )
        OutlinedTextField(
            value = candlesPath,
            onValueChange = { candlesPath = it },
            label = { Text(strings.customApiPathLabel) },
            singleLine = true,
            colors = tfColors,
            modifier = Modifier.fillMaxWidth()
        )

        Text(strings.customApiAuthModeLabel, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("NONE", "QUERY_PARAM", "HEADER", "BEARER", "HMAC_SHA256_HEADER").forEach { mode ->
                FilterChip(
                    selected = authMode == mode,
                    onClick = { authMode = mode },
                    label = { Text(mode) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = palette.accentDim, selectedLabelColor = palette.accent)
                )
            }
        }

        if (authMode != "NONE") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (authMode == "QUERY_PARAM" || authMode == "HEADER" || authMode == "HMAC_SHA256_HEADER") {
                    OutlinedTextField(
                        value = authParamName,
                        onValueChange = { authParamName = it },
                        label = { Text("Header / Param") },
                        singleLine = true,
                        colors = tfColors,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = apiKeyVal,
                    onValueChange = { apiKeyVal = it },
                    label = { Text("API Key / Token") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    colors = tfColors,
                    modifier = Modifier.weight(1.3f)
                )
            }
            if (authMode == "HMAC_SHA256_HEADER") {
                OutlinedTextField(
                    value = apiSecretVal,
                    onValueChange = { apiSecretVal = it },
                    label = { Text("API Secret (HMAC-SHA256)") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    colors = tfColors,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        OutlinedTextField(
            value = dataArrayPath,
            onValueChange = { dataArrayPath = it },
            label = { Text(strings.customApiJsonPathLabel) },
            singleLine = true,
            colors = tfColors,
            modifier = Modifier.fillMaxWidth()
        )

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedTextField(value = tsField, onValueChange = { tsField = it }, label = { Text("T") }, singleLine = true, colors = tfColors, modifier = Modifier.weight(1f))
            OutlinedTextField(value = openField, onValueChange = { openField = it }, label = { Text("O") }, singleLine = true, colors = tfColors, modifier = Modifier.weight(1f))
            OutlinedTextField(value = highField, onValueChange = { highField = it }, label = { Text("H") }, singleLine = true, colors = tfColors, modifier = Modifier.weight(1f))
            OutlinedTextField(value = lowField, onValueChange = { lowField = it }, label = { Text("L") }, singleLine = true, colors = tfColors, modifier = Modifier.weight(1f))
            OutlinedTextField(value = closeField, onValueChange = { closeField = it }, label = { Text("C") }, singleLine = true, colors = tfColors, modifier = Modifier.weight(1f))
            OutlinedTextField(value = volField, onValueChange = { volField = it }, label = { Text("V") }, singleLine = true, colors = tfColors, modifier = Modifier.weight(1f))
        }

        validationError?.let { err ->
            Text(err, style = MaterialTheme.typography.labelSmall, color = palette.bear)
        }
        lastTestResult?.let { res ->
            Text(
                "${res.statusCode}: ${res.message} ${res.accountSummary}",
                style = MaterialTheme.typography.labelSmall,
                color = if (res.success) palette.bull else palette.bear
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    val urlCheck = UrlSecurityValidator.validateHttpsEndpoint(baseUrl)
                    if (!urlCheck.isValid) {
                        validationError = urlCheck.errorMessage
                    } else {
                        val creds = mapOf("apiKey" to apiKeyVal, "apiSecret" to apiSecretVal)
                        onTestCustom(buildEntity(), creds)
                    }
                },
                enabled = !isTesting,
                modifier = Modifier.weight(1f)
            ) {
                Text(strings.customApiTestBtn, color = InfoBlue)
            }
            Button(
                onClick = {
                    val urlCheck = UrlSecurityValidator.validateHttpsEndpoint(baseUrl)
                    if (!urlCheck.isValid) {
                        validationError = urlCheck.errorMessage
                    } else {
                        val creds = mapOf("apiKey" to apiKeyVal, "apiSecret" to apiSecretVal)
                        onSaveCustom(buildEntity(), creds)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                modifier = Modifier.weight(1f).testTag("save_custom_api_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(strings.customApiCreateBtn, fontWeight = FontWeight.Bold)
            }
        }
    }
}
