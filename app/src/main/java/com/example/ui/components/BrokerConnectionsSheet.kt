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
import androidx.compose.foundation.layout.defaultMinSize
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.ApiConnectionEntity
import com.example.data.local.CustomProviderEntity
import com.example.data.network.AuthTestResult
import com.example.data.network.CustomProviderPreset
import com.example.data.network.CustomProviderPresetCatalog
import com.example.data.network.ProviderCatalog
import com.example.data.network.ProviderCategory
import com.example.data.network.ProviderSpec
import com.example.data.security.LocalCredentialCrypto
import com.example.data.security.UrlSecurityValidator
import com.example.i18n.AppLanguage
import com.example.i18n.LocalStrings
import com.example.model.AssetClass
import com.example.ui.theme.LocalDegenColors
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
    var dismissedErrorDialog by remember(lastTestResult) { mutableStateOf(false) }

    val allSpecs = remember(customProviders) {
        ProviderCatalog.builtInProviders + customProviders.mapNotNull {
            ProviderCatalog.findSpec(it.providerId, customProviders)
        }
    }
    val connMap = remember(connections) { connections.associateBy { it.providerId } }

    if (lastTestResult != null && !lastTestResult.success && !dismissedErrorDialog) {
        AlertDialog(
            onDismissRequest = { dismissedErrorDialog = true },
            containerColor = palette.surface,
            titleContentColor = palette.bear,
            textContentColor = palette.textPrimary,
            modifier = Modifier.testTag("connection_validation_dialog"),
            icon = {
                Icon(
                    imageVector = Icons.Default.ErrorOutline,
                    contentDescription = strings.validationDialogErrorTitle,
                    tint = palette.bear
                )
            },
            title = {
                Text(
                    text = lastTestResult.accountSummary.takeIf { it.isNotBlank() }
                        ?: strings.validationDialogErrorTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = lastTestResult.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textPrimary
                    )
                    if (lastTestResult.errorHint.isNotBlank()) {
                        Text(
                            text = lastTestResult.errorHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = { dismissedErrorDialog = true },
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("validation_dialog_dismiss_btn")
                ) {
                    Text(
                        text = strings.validationDialogCloseBtn,
                        color = palette.accent,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        )
    }

    Surface(
        color = palette.surface,
        shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .heightIn(max = 650.dp)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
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
                                .defaultMinSize(minHeight = 48.dp)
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
                                Icon(Icons.Default.Close, contentDescription = "Clear search", tint = palette.textSecondary, modifier = Modifier.size(16.dp))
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
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .heightIn(min = 120.dp)
                            .testTag("brokers_list"),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(shown, key = { it.providerId }) { spec ->
                            val conn = connMap[spec.providerId]
                            val hasCreds = conn != null && conn.encryptedPayload.isNotBlank()
                            val customEntity = customProviders.firstOrNull { it.providerId == spec.providerId }
                            val detectedCustomPreset = customEntity?.let { CustomProviderPresetCatalog.detectForEntity(it) }
                                val isFixed = ProviderCatalog.isFixedDefault(spec.providerId)
                                val (badgeText, badgeCol) = when {
                                    conn?.lastTestStatus == "OK" -> "OK" to palette.bull
                                    conn?.lastTestStatus == "ERROR" -> "ERR" to palette.bear
                                    hasCreds -> strings.connectedBadge to palette.accent
                                    isFixed -> (if (strings.language == AppLanguage.ES) "FIJO" else "FIXED") to palette.accent
                                    spec.hasPublicCandlesWithoutKey -> strings.publicOnlyBadge to palette.info
                                    else -> strings.keyRequiredBadge to palette.warning
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("provider_row_${spec.providerId}")
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(palette.card)
                                        .border(1.dp, if (hasCreds || isFixed) palette.accent.copy(alpha = 0.4f) else palette.border, RoundedCornerShape(10.dp))
                                        .clickable { editingProvider = spec }
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (detectedCustomPreset != null) {
                                        ProviderInitialsAvatar(
                                            initials = detectedCustomPreset.badgeInitials,
                                            brandColor = Color(detectedCustomPreset.brandColorHex),
                                            sizeDp = 30
                                        )
                                    } else {
                                        Icon(
                                            imageVector = if (conn?.lastTestStatus == "OK" || isFixed) Icons.Default.CheckCircle else Icons.Default.Key,
                                            contentDescription = null,
                                            tint = badgeCol,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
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
}

@Composable
private fun ProviderInitialsAvatar(
    initials: String,
    brandColor: Color,
    sizeDp: Int = 34
) {
    val fgColor = if (brandColor.luminance() > 0.45f) Color(0xFF0D1117) else Color.White
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(sizeDp.dp)
            .clip(CircleShape)
            .background(brandColor)
            .border(1.dp, brandColor.copy(alpha = 0.85f), CircleShape)
    ) {
        Text(
            text = initials,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = if (initials.length > 2) 10.sp else 11.sp),
            color = fgColor,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
private fun ConnectionValidationBanner(
    result: AuthTestResult,
    modifier: Modifier = Modifier
) {
    val palette = LocalDegenColors.current
    val col = if (result.success) palette.bull else palette.bear
    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag("connection_validation_banner")
            .clip(RoundedCornerShape(10.dp))
            .background(col.copy(alpha = 0.12f))
            .border(1.dp, col.copy(alpha = 0.85f), RoundedCornerShape(10.dp))
            .padding(10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(
            imageVector = if (result.success) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
            contentDescription = result.statusCode,
            tint = col,
            modifier = Modifier.size(18.dp).padding(top = 2.dp)
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
            val header = if (result.success) {
                "${result.statusCode}: ${result.message}"
            } else {
                result.accountSummary.takeIf { it.isNotBlank() }?.let { "${result.statusCode}: $it" }
                    ?: "${result.statusCode}: ${result.message}"
            }
            Text(
                text = header,
                style = MaterialTheme.typography.labelMedium,
                color = col,
                fontWeight = FontWeight.Bold
            )
            val detail = if (result.success) result.accountSummary else result.message
            if (detail.isNotBlank() && detail != header) {
                Text(detail, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary)
            }
            if (!result.success && result.errorHint.isNotBlank()) {
                Text(result.errorHint, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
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
        mutableStateOf(
            spec.sampleSymbols.firstOrNull()
                ?: customSpec?.let { CustomProviderPresetCatalog.probeSymbolFor(it) }
                ?: "BTCUSDT"
        )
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
                            .defaultMinSize(minHeight = 48.dp)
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
            ConnectionValidationBanner(result = lastTestResult)
        } else if (existingConn != null && existingConn.lastTestMessage.isNotBlank()) {
            val col = if (existingConn.lastTestStatus == "OK") palette.bull else palette.warning
            Text("${existingConn.lastTestStatus}: ${existingConn.lastTestMessage}", style = MaterialTheme.typography.labelSmall, color = col)
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { onTest(fieldValues.toMap(), env) },
                enabled = !isTesting,
                modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("test_connection_button")
            ) {
                Text(if (isTesting) "..." else strings.testConnectionBtn, color = palette.info, fontWeight = FontWeight.Bold)
            }
            if (spec.credentialFields.isNotEmpty()) {
                Button(
                    onClick = { onSave(fieldValues.toMap(), env) },
                    colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                    modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("save_credentials_button")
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
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("disable_public_api_button")
                ) {
                    Text(strings.disablePublicApiBtn, color = palette.warning, fontWeight = FontWeight.Bold)
                }
            } else if (existingConn == null || existingConn.encryptedPayload.isBlank()) {
                Button(
                    onClick = onEnablePublic,
                    colors = ButtonDefaults.buttonColors(containerColor = palette.info.copy(alpha = 0.16f), contentColor = palette.info),
                    modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp).testTag("enable_public_api_button")
                ) {
                    Text(strings.enablePublicApiBtn, fontWeight = FontWeight.Bold)
                }
            }
        }

        if (existingConn != null && existingConn.encryptedPayload.isNotBlank()) {
            OutlinedButton(
                onClick = onDeleteCreds,
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
            ) {
                Icon(Icons.Default.Delete, contentDescription = null, tint = palette.bear, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.deleteCredentialsBtn, color = palette.bear)
            }
        }

        HorizontalDivider(color = palette.border)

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
                colors = ButtonDefaults.buttonColors(containerColor = palette.card, contentColor = palette.accent),
                modifier = Modifier.defaultMinSize(minHeight = 48.dp)
            ) {
                Text(strings.addSymbolFromProvider)
            }
        }

        if (customSpec != null && onDeleteCustom != null) {
            OutlinedButton(
                onClick = onDeleteCustom,
                modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp)
            ) {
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
    var wsUrl by remember { mutableStateOf("") }
    var probeSymbol by remember { mutableStateOf("BTCUSDT") }
    var validationError by remember { mutableStateOf<String?>(null) }
    var detectedPreset by remember { mutableStateOf<CustomProviderPreset?>(null) }
    var lastAutoAppliedPresetId by remember { mutableStateOf<String?>(null) }

    fun applyPreset(preset: CustomProviderPreset, overwriteName: Boolean = false) {
        if (overwriteName) name = preset.displayName
        shortName = preset.shortName
        assetClass = preset.assetClass.name
        baseUrl = preset.baseUrl
        candlesPath = preset.candlesPath
        authMode = preset.authMode
        authParamName = preset.authParamName
        dataArrayPath = preset.dataArrayPath
        tsField = preset.timestampField
        openField = preset.openField
        highField = preset.highField
        lowField = preset.lowField
        closeField = preset.closeField
        volField = preset.volumeField
        tsUnit = preset.timestampUnit
        tf1m = preset.tf1m
        tf5m = preset.tf5m
        tf15m = preset.tf15m
        tf1h = preset.tf1h
        tf4h = preset.tf4h
        tf1d = preset.tf1d
        probeSymbol = preset.defaultProbeSymbol
        validationError = null
    }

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
            wsUrl = wsUrl.trim(),
            createdAtMs = System.currentTimeMillis()
        )
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(strings.customApiQuickTemplate, style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CustomProviderPresetCatalog.presets.forEach { preset ->
                val isSelected = detectedPreset?.id == preset.id
                FilterChip(
                    selected = isSelected,
                    onClick = {
                        detectedPreset = preset
                        lastAutoAppliedPresetId = preset.id
                        applyPreset(preset, overwriteName = true)
                    },
                    leadingIcon = {
                        ProviderInitialsAvatar(
                            initials = preset.badgeInitials,
                            brandColor = Color(preset.brandColorHex),
                            sizeDp = 20
                        )
                    },
                    label = { Text(preset.shortName) },
                    modifier = Modifier.testTag("custom_preset_chip_${preset.id}"),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = palette.accentDim,
                        selectedLabelColor = palette.accent
                    )
                )
            }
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
                onValueChange = { typed ->
                    name = typed
                    val match = CustomProviderPresetCatalog.detectProvider(typed)
                    detectedPreset = match
                    if (match != null && match.id != lastAutoAppliedPresetId) {
                        lastAutoAppliedPresetId = match.id
                        applyPreset(match, overwriteName = false)
                    } else if (match == null && typed.isBlank()) {
                        lastAutoAppliedPresetId = null
                    }
                },
                label = { Text(strings.customApiNameLabel) },
                placeholder = { Text("Ej. Binance, Yahoo, OANDA, TwelveData…", color = palette.textMuted) },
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
                modifier = Modifier.weight(0.8f).testTag("custom_api_shortname_input")
            )
        }

        detectedPreset?.let { preset ->
            val brandColor = Color(preset.brandColorHex)
            val noteText = if (strings.language == AppLanguage.ES) preset.notesEs else preset.notesEn
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("detected_provider_badge")
                    .clip(RoundedCornerShape(10.dp))
                    .background(brandColor.copy(alpha = 0.12f))
                    .border(1.dp, brandColor.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ProviderInitialsAvatar(
                    initials = preset.badgeInitials,
                    brandColor = brandColor,
                    sizeDp = 32
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = preset.displayName,
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(5.dp))
                                .background(palette.accentDim)
                                .padding(horizontal = 5.dp, vertical = 2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = strings.customApiAutoDetectedBadge,
                                tint = palette.accent,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = strings.customApiAutoDetectedBadge,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                                color = palette.accent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Text(
                        text = noteText,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
            }
        }

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(AssetClass.CRYPTO, AssetClass.GOLD, AssetClass.INDEX, AssetClass.FOREX, AssetClass.STOCK).forEach { cls ->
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
            modifier = Modifier.fillMaxWidth().testTag("custom_api_path_input")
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
                    modifier = Modifier.weight(1.3f).testTag("custom_api_key_input")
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

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = dataArrayPath,
                onValueChange = { dataArrayPath = it },
                label = { Text(strings.customApiJsonPathLabel) },
                singleLine = true,
                colors = tfColors,
                modifier = Modifier.weight(1.4f).testTag("custom_api_jsonpath_input")
            )
            OutlinedTextField(
                value = probeSymbol,
                onValueChange = { probeSymbol = it },
                label = { Text(strings.customApiProbeSymbolLabel) },
                singleLine = true,
                colors = tfColors,
                modifier = Modifier.weight(0.9f).testTag("custom_api_probe_symbol_input")
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedTextField(value = tsField, onValueChange = { tsField = it }, label = { Text("T") }, singleLine = true, colors = tfColors, modifier = Modifier.weight(1f))
            OutlinedTextField(value = openField, onValueChange = { openField = it }, label = { Text("O") }, singleLine = true, colors = tfColors, modifier = Modifier.weight(1f))
            OutlinedTextField(value = highField, onValueChange = { highField = it }, label = { Text("H") }, singleLine = true, colors = tfColors, modifier = Modifier.weight(1f))
            OutlinedTextField(value = lowField, onValueChange = { lowField = it }, label = { Text("L") }, singleLine = true, colors = tfColors, modifier = Modifier.weight(1f))
            OutlinedTextField(value = closeField, onValueChange = { closeField = it }, label = { Text("C") }, singleLine = true, colors = tfColors, modifier = Modifier.weight(1f))
            OutlinedTextField(value = volField, onValueChange = { volField = it }, label = { Text("V") }, singleLine = true, colors = tfColors, modifier = Modifier.weight(1f))
        }

        Text(
            text = if (strings.language == AppLanguage.ES) "Unidad timestamp" else "Timestamp unit",
            style = MaterialTheme.typography.labelSmall,
            color = palette.textSecondary
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("AUTO", "MS", "SEC", "ISO").forEach { unit ->
                FilterChip(
                    selected = tsUnit == unit,
                    onClick = { tsUnit = unit },
                    label = { Text(unit) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = palette.accentDim, selectedLabelColor = palette.accent)
                )
            }
        }

        Text(
            text = if (strings.language == AppLanguage.ES) "Mapeo de temporalidades" else "Timeframe mapping",
            style = MaterialTheme.typography.labelSmall,
            color = palette.textSecondary
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedTextField(value = tf1m, onValueChange = { tf1m = it }, label = { Text("1m") }, singleLine = true, colors = tfColors, modifier = Modifier.weight(1f))
            OutlinedTextField(value = tf5m, onValueChange = { tf5m = it }, label = { Text("5m") }, singleLine = true, colors = tfColors, modifier = Modifier.weight(1f))
            OutlinedTextField(value = tf15m, onValueChange = { tf15m = it }, label = { Text("15m") }, singleLine = true, colors = tfColors, modifier = Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedTextField(value = tf1h, onValueChange = { tf1h = it }, label = { Text("1h") }, singleLine = true, colors = tfColors, modifier = Modifier.weight(1f))
            OutlinedTextField(value = tf4h, onValueChange = { tf4h = it }, label = { Text("4h") }, singleLine = true, colors = tfColors, modifier = Modifier.weight(1f))
            OutlinedTextField(value = tf1d, onValueChange = { tf1d = it }, label = { Text("1d") }, singleLine = true, colors = tfColors, modifier = Modifier.weight(1f))
        }

        OutlinedTextField(
            value = wsUrl,
            onValueChange = {
                wsUrl = it
                validationError = null
            },
            label = {
                Text(
                    if (strings.language == AppLanguage.ES) "WebSocket URL (opcional wss:// · solo metadata, streaming vía REST)"
                    else "WebSocket URL (optional wss:// · metadata only, REST polling)"
                )
            },
            placeholder = { Text("wss://...", color = palette.textMuted) },
            singleLine = true,
            colors = tfColors,
            modifier = Modifier.fillMaxWidth().testTag("custom_api_wsurl_input")
        )

        validationError?.let { err ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(palette.bear.copy(alpha = 0.12f))
                    .border(1.dp, palette.bear, RoundedCornerShape(8.dp))
                    .padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.ErrorOutline, contentDescription = null, tint = palette.bear, modifier = Modifier.size(16.dp))
                Text(err, style = MaterialTheme.typography.labelSmall, color = palette.bear)
            }
        }
        lastTestResult?.let { res ->
            ConnectionValidationBanner(result = res)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = {
                    val urlCheck = UrlSecurityValidator.validateHttpsEndpoint(baseUrl)
                    val wsCheck = if (wsUrl.isNotBlank()) UrlSecurityValidator.validateWssEndpoint(wsUrl) else null
                    if (!urlCheck.isValid) {
                        validationError = urlCheck.errorMessage
                    } else if (wsCheck != null && !wsCheck.isValid) {
                        validationError = wsCheck.errorMessage
                    } else {
                        validationError = null
                        val creds = buildMap {
                            put("apiKey", apiKeyVal)
                            put("apiSecret", apiSecretVal)
                            if (probeSymbol.isNotBlank()) put("__probeSymbol", probeSymbol.trim())
                        }
                        onTestCustom(buildEntity(), creds)
                    }
                },
                enabled = !isTesting,
                modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("test_custom_api_button")
            ) {
                Text(if (isTesting) "..." else strings.customApiTestBtn, color = palette.info)
            }
            Button(
                onClick = {
                    val urlCheck = UrlSecurityValidator.validateHttpsEndpoint(baseUrl)
                    val wsCheck = if (wsUrl.isNotBlank()) UrlSecurityValidator.validateWssEndpoint(wsUrl) else null
                    if (!urlCheck.isValid) {
                        validationError = urlCheck.errorMessage
                    } else if (wsCheck != null && !wsCheck.isValid) {
                        validationError = wsCheck.errorMessage
                    } else {
                        validationError = null
                        val creds = mapOf("apiKey" to apiKeyVal, "apiSecret" to apiSecretVal)
                        onSaveCustom(buildEntity(), creds)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = palette.accent, contentColor = palette.onAccent),
                modifier = Modifier.weight(1f).defaultMinSize(minHeight = 48.dp).testTag("save_custom_api_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(strings.customApiCreateBtn, fontWeight = FontWeight.Bold)
            }
        }
    }
}
