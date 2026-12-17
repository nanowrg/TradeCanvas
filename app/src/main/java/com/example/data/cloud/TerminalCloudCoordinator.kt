package com.example.data.cloud

import android.content.Context
import com.example.data.local.AlertRuleEntity
import com.example.data.local.ChartDrawingEntity
import com.example.data.local.CustomProviderEntity
import com.example.data.local.DegenDatabase
import com.example.data.local.PineScriptEntity
import com.example.data.local.PreferencesStore
import com.example.data.local.WatchlistEntity
import com.example.data.local.WatchlistGroupEntity
import com.example.data.local.WatchlistGroupItemEntity
import com.example.i18n.AppLanguage
import com.example.i18n.stringsFor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

data class CloudSyncUiState(
    val user: CloudUser? = null,
    val isSigningIn: Boolean = false,
    val isSyncing: Boolean = false,
    val autoSyncEnabled: Boolean = true,
    val lastSyncedAtMs: Long = 0L,
    val errorMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class TerminalCloudCoordinator(
    private val appContext: Context,
    private val db: DegenDatabase,
    private val prefsStore: PreferencesStore
) {
    private val authManager = CloudAuthManager(appContext)
    private val syncRepo = CloudSyncRepository(appContext, db, prefsStore)

    private val _state = MutableStateFlow(CloudSyncUiState())
    val state: StateFlow<CloudSyncUiState> = _state.asStateFlow()

    private val started = AtomicBoolean(false)
    private val silentAttempted = AtomicBoolean(false)

    fun start(
        scope: CoroutineScope,
        languageProvider: () -> AppLanguage,
        onToast: (String) -> Unit
    ) {
        if (!started.compareAndSet(false, true)) return

        scope.launch {
            combine(
                authManager.observeAuthState(),
                prefsStore.cloudSyncLocalFlow
            ) { user, local ->
                user to local
            }.collectLatest { (user, local) ->
                _state.update {
                    it.copy(
                        user = user,
                        autoSyncEnabled = local.autoSyncEnabled,
                        lastSyncedAtMs = local.lastSyncedAtMs
                    )
                }
            }
        }

        scope.launch {
            combine(
                authManager.observeAuthState(),
                prefsStore.cloudSyncLocalFlow.map { it.autoSyncEnabled }.distinctUntilChanged()
            ) { user, autoSync ->
                user to autoSync
            }.distinctUntilChanged { a, b ->
                a.first?.uid == b.first?.uid && a.second == b.second
            }.collectLatest { (user, autoSync) ->
                if (user == null || !autoSync) return@collectLatest
                _state.update { it.copy(isSyncing = true, errorMessage = null) }
                when (val res = syncRepo.performFullSync(user)) {
                    is SyncExecutionResult.Success -> {
                        _state.update {
                            it.copy(isSyncing = false, lastSyncedAtMs = res.syncedAtMs, errorMessage = null)
                        }
                    }
                    is SyncExecutionResult.Failure -> {
                        _state.update {
                            it.copy(
                                isSyncing = false,
                                errorMessage = mapErrorText(res.error, languageProvider())
                            )
                        }
                    }
                }
                try {
                    syncRepo.observeRealtimeSync(user.uid).collect { err ->
                        if (err != null) {
                            _state.update {
                                it.copy(errorMessage = mapErrorText(err, languageProvider()))
                            }
                        }
                    }
                } catch (ce: CancellationException) {
                    throw ce
                }
            }
        }

        observeLocalChangesForPush(scope, languageProvider)
    }

    private fun observeLocalChangesForPush(
        scope: CoroutineScope,
        languageProvider: () -> AppLanguage
    ) {
        scope.launch(Dispatchers.IO) {
            prefsStore.prefsFlow
                .combine(prefsStore.cloudSyncLocalFlow) { prefs, meta ->
                    Triple(prefs, meta.prefsUpdatedAtMs, meta.autoSyncEnabled)
                }
                .distinctUntilChanged { a, b -> a.second == b.second && a.third == b.third }
                .debounce(650L)
                .collectLatest { (prefs, updatedAtMs, autoSync) ->
                    if (!autoSync || updatedAtMs <= 0L || syncRepo.isApplyingRemoteChanges) return@collectLatest
                    if (_state.value.user == null) return@collectLatest
                    val res = syncRepo.pushPreferences(prefs, updatedAtMs)
                    if (res is SyncExecutionResult.Failure) {
                        _state.update { it.copy(errorMessage = mapErrorText(res.error, languageProvider())) }
                    }
                }
        }

        scope.launch(Dispatchers.IO) {
            var prev = emptyMap<String, ChartDrawingEntity>()
            var seeded = false
            db.drawingDao().observeAll().collect { list ->
                val cur = list.associateBy { it.id }
                if (!seeded) {
                    prev = cur
                    seeded = true
                    return@collect
                }
                if (syncRepo.isApplyingRemoteChanges) {
                    prev = cur
                    return@collect
                }
                val changed = cur.values.filter { prev[it.id] != it }
                prev = cur
                for (item in changed) {
                    syncRepo.pushDrawing(item, deleted = false)
                }
            }
        }

        scope.launch(Dispatchers.IO) {
            var prev = emptyMap<String, PineScriptEntity>()
            var seeded = false
            db.pineScriptDao().observeScripts().collect { list ->
                val cur = list.associateBy { it.id }
                if (!seeded) {
                    prev = cur
                    seeded = true
                    return@collect
                }
                if (syncRepo.isApplyingRemoteChanges) {
                    prev = cur
                    return@collect
                }
                val changed = cur.values.filter { oldOrNew ->
                    val old = prev[oldOrNew.id]
                    old != oldOrNew && (!oldOrNew.isBuiltIn || old?.isActive != oldOrNew.isActive || old?.inputOverridesJson != oldOrNew.inputOverridesJson)
                }
                prev = cur
                for (item in changed) {
                    syncRepo.pushPineScript(item, deleted = false)
                }
            }
        }

        scope.launch(Dispatchers.IO) {
            var prev = emptyMap<String, WatchlistEntity>()
            var seeded = false
            db.watchlistDao().observeWatchlist().collect { list ->
                val cur = list.associateBy { "${it.exchange}|${it.symbol}" }
                if (!seeded) {
                    prev = cur
                    seeded = true
                    return@collect
                }
                if (syncRepo.isApplyingRemoteChanges) {
                    prev = cur
                    return@collect
                }
                val changed = cur.entries.filter { (key, item) ->
                    val old = prev[key]
                    old != item && (old != null || item.isFavorite || item.sortOrder >= 200)
                }.map { it.value }
                prev = cur
                for (item in changed) {
                    syncRepo.pushWatchlistItem(item, deleted = false)
                }
            }
        }

        scope.launch(Dispatchers.IO) {
            var prevGroups = emptyMap<String, Pair<WatchlistGroupEntity, List<WatchlistGroupItemEntity>>>()
            var seeded = false
            combine(
                db.watchlistGroupDao().observeGroups(),
                db.watchlistGroupDao().observeAllGroupItems()
            ) { groups, items ->
                val grouped = items.groupBy { it.groupId }
                groups.associate { g -> g.id to (g to (grouped[g.id] ?: emptyList())) }
            }.debounce(450L).collect { cur ->
                if (!seeded) {
                    prevGroups = cur
                    seeded = true
                    return@collect
                }
                if (syncRepo.isApplyingRemoteChanges) {
                    prevGroups = cur
                    return@collect
                }
                val changed = cur.entries.filter { (id, pair) -> prevGroups[id] != pair }.map { it.value }
                prevGroups = cur
                for ((group, items) in changed) {
                    syncRepo.pushWatchlistGroup(group, items, deleted = false)
                }
            }
        }

        scope.launch(Dispatchers.IO) {
            var prev = emptyMap<String, AlertRuleEntity>()
            var seeded = false
            db.alertDao().observeRules().collect { list ->
                val cur = list.associateBy { FirestoreSyncModels.alertRuleDocId(it) }
                if (!seeded) {
                    prev = cur
                    seeded = true
                    return@collect
                }
                if (syncRepo.isApplyingRemoteChanges) {
                    prev = cur
                    return@collect
                }
                val changed = cur.entries.filter { (docId, rule) ->
                    val old = prev[docId]
                    old == null || old.enabled != rule.enabled
                }.map { it.value }
                prev = cur
                for (rule in changed) {
                    syncRepo.pushAlertRule(rule, deleted = false)
                }
            }
        }

        scope.launch(Dispatchers.IO) {
            var prev = emptyMap<String, CustomProviderEntity>()
            var seeded = false
            db.customProviderDao().observeAll().collect { list ->
                val cur = list.associateBy { it.providerId }
                if (!seeded) {
                    prev = cur
                    seeded = true
                    return@collect
                }
                if (syncRepo.isApplyingRemoteChanges) {
                    prev = cur
                    return@collect
                }
                val changed = cur.values.filter { prev[it.providerId] != it }
                prev = cur
                for (provider in changed) {
                    syncRepo.pushCustomProvider(provider, deleted = false)
                }
            }
        }
    }

    fun trySilentSignInOnce(
        scope: CoroutineScope,
        activityContext: Context
    ) {
        if (!silentAttempted.compareAndSet(false, true)) return
        scope.launch {
            val local = prefsStore.cloudSyncLocalFlow.first()
            if (local.explicitSignOut || authManager.currentUserOrNull() != null) return@launch
            authManager.trySilentGoogleSignIn(activityContext)
        }
    }

    fun signInWithGoogle(
        scope: CoroutineScope,
        activityContext: Context,
        languageProvider: () -> AppLanguage,
        onToast: (String) -> Unit
    ) {
        scope.launch {
            val strings = stringsFor(languageProvider())
            _state.update { it.copy(isSigningIn = true, errorMessage = null) }
            when (val res = authManager.signInWithGoogle(activityContext)) {
                is CloudAuthResult.Success -> {
                    prefsStore.setCloudExplicitSignOut(false)
                    _state.update { it.copy(user = res.user, isSigningIn = false, errorMessage = null) }
                    onToast("${strings.cloudSyncSignedInMsg}: ${res.user.email.ifBlank { res.user.displayName }}")
                }
                is CloudAuthResult.Cancelled -> {
                    _state.update { it.copy(isSigningIn = false) }
                }
                is CloudAuthResult.NoCredentials -> {
                    _state.update { it.copy(isSigningIn = false, errorMessage = strings.cloudSyncNoGoogleAccountErr) }
                    onToast(strings.cloudSyncNoGoogleAccountErr)
                }
                is CloudAuthResult.Failure -> {
                    _state.update { it.copy(isSigningIn = false, errorMessage = res.message) }
                    onToast(res.message)
                }
            }
        }
    }

    fun syncNow(
        scope: CoroutineScope,
        languageProvider: () -> AppLanguage,
        onToast: (String) -> Unit
    ) {
        val user = _state.value.user ?: authManager.currentUserOrNull() ?: return
        scope.launch {
            val strings = stringsFor(languageProvider())
            _state.update { it.copy(isSyncing = true, errorMessage = null) }
            when (val res = syncRepo.performFullSync(user)) {
                is SyncExecutionResult.Success -> {
                    _state.update { it.copy(isSyncing = false, lastSyncedAtMs = res.syncedAtMs, errorMessage = null) }
                    onToast(strings.cloudSyncSuccessMsg)
                }
                is SyncExecutionResult.Failure -> {
                    val errText = mapErrorText(res.error, languageProvider())
                    _state.update { it.copy(isSyncing = false, errorMessage = errText) }
                    onToast(errText)
                }
            }
        }
    }

    fun signOut(
        scope: CoroutineScope,
        activityContext: Context,
        languageProvider: () -> AppLanguage,
        onToast: (String) -> Unit
    ) {
        scope.launch {
            prefsStore.setCloudExplicitSignOut(true)
            authManager.signOut(activityContext)
            _state.update {
                it.copy(
                    user = null,
                    isSigningIn = false,
                    isSyncing = false,
                    errorMessage = null
                )
            }
            onToast(stringsFor(languageProvider()).cloudSyncSignedOutMsg)
        }
    }

    fun setAutoSyncEnabled(scope: CoroutineScope, enabled: Boolean) {
        scope.launch {
            prefsStore.setCloudAutoSyncEnabled(enabled)
        }
    }

    suspend fun onDrawingsDeleted(deleted: List<ChartDrawingEntity>) {
        deleted.forEach { syncRepo.pushDrawing(it, deleted = true) }
    }

    suspend fun onPineScriptDeleted(deleted: PineScriptEntity) {
        if (!deleted.isBuiltIn) syncRepo.pushPineScript(deleted, deleted = true)
    }

    suspend fun onWatchlistItemDeleted(deleted: WatchlistEntity) {
        syncRepo.pushWatchlistItem(deleted, deleted = true)
    }

    suspend fun onWatchlistGroupDeleted(group: WatchlistGroupEntity, items: List<WatchlistGroupItemEntity>) {
        syncRepo.pushWatchlistGroup(group, items, deleted = true)
    }

    suspend fun onAlertRuleDeleted(deleted: AlertRuleEntity) {
        syncRepo.pushAlertRule(deleted, deleted = true)
    }

    suspend fun onCustomProviderDeleted(deleted: CustomProviderEntity) {
        syncRepo.pushCustomProvider(deleted, deleted = true)
    }

    private fun mapErrorText(err: FirestoreErrorUi, lang: AppLanguage): String {
        val strings = stringsFor(lang)
        return when (err) {
            is FirestoreErrorUi.PermissionDenied -> strings.cloudSyncErrPermission
            is FirestoreErrorUi.NetworkUnavailable -> strings.cloudSyncErrNetwork
            is FirestoreErrorUi.Conflict -> err.detail
            is FirestoreErrorUi.Generic -> "${strings.cloudSyncErrGeneric}: ${err.detail}"
        }
    }
}
