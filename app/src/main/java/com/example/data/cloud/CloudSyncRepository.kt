package com.example.data.cloud

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.example.BuildConfig
import com.example.R
import com.example.data.local.AlertRuleEntity
import com.example.data.local.AppPrefs
import com.example.data.local.ChartDrawingEntity
import com.example.data.local.CustomProviderEntity
import com.example.data.local.DegenDatabase
import com.example.data.local.PineScriptEntity
import com.example.data.local.PreferencesStore
import com.example.data.local.WatchlistEntity
import com.example.data.local.WatchlistGroupEntity
import com.example.data.local.WatchlistGroupItemEntity
import com.example.data.repository.AlertDispatcher
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.QuerySnapshot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicBoolean

internal class CloudSyncMetadataStore(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("degen_cloud_sync_meta", Context.MODE_PRIVATE)

    fun getUpdatedAt(collection: String, docId: String): Long =
        prefs.getLong("upd_${collection}_$docId", 0L)

    fun setUpdatedAt(collection: String, docId: String, tsMs: Long) {
        prefs.edit()
            .putLong("upd_${collection}_$docId", tsMs.coerceAtLeast(0L))
            .remove("del_${collection}_$docId")
            .apply()
    }

    fun getDeletedAt(collection: String, docId: String): Long =
        prefs.getLong("del_${collection}_$docId", 0L)

    fun markDeleted(collection: String, docId: String, tsMs: Long) {
        prefs.edit()
            .putLong("del_${collection}_$docId", tsMs.coerceAtLeast(0L))
            .putLong("upd_${collection}_$docId", tsMs.coerceAtLeast(0L))
            .apply()
    }

    fun isWatchlistModified(docId: String): Boolean =
        prefs.getBoolean("wl_mod_$docId", false)

    fun markWatchlistModified(docId: String, tsMs: Long) {
        prefs.edit()
            .putBoolean("wl_mod_$docId", true)
            .putLong("upd_${COL_WATCHLIST}_$docId", tsMs.coerceAtLeast(0L))
            .remove("del_${COL_WATCHLIST}_$docId")
            .apply()
    }

    companion object {
        const val COL_WATCHLIST = "watchlist_items"
        const val COL_GROUPS = "watchlist_groups"
        const val COL_DRAWINGS = "drawings"
        const val COL_SCRIPTS = "pine_scripts"
        const val COL_ALERTS = "alert_rules"
        const val COL_PROVIDERS = "custom_providers"
    }
}

sealed interface SyncExecutionResult {
    data class Success(val syncedAtMs: Long) : SyncExecutionResult
    data class Failure(val error: FirestoreErrorUi) : SyncExecutionResult
}

class CloudSyncRepository(
    private val appContext: Context,
    private val db: DegenDatabase,
    private val prefsStore: PreferencesStore
) {
    internal val metaStore = CloudSyncMetadataStore(appContext)
    private val applyingRemote = AtomicBoolean(false)
    private val lastSignatures = ConcurrentHashMap<String, String>()

    val isApplyingRemoteChanges: Boolean
        get() = applyingRemote.get()

    private fun isFirebaseReady(): Boolean = runCatching {
        if (FirebaseApp.getApps(appContext).isNotEmpty()) true
        else FirebaseApp.initializeApp(appContext) != null
    }.getOrDefault(false)

    private fun firestoreOrNull(): FirebaseFirestore? {
        if (!isFirebaseReady()) return null
        return runCatching {
            val dbId = appContext.getString(R.string.firestore_database_id)
            FirebaseFirestore.getInstance(dbId)
        }.getOrNull()
    }

    fun currentAuthenticatedUidOrNull(): String? {
        if (!isFirebaseReady()) return null
        return runCatching { Firebase.auth.currentUser?.uid?.takeIf { it.isNotBlank() } }.getOrNull()
    }

    private fun requireAuthenticatedContext(): Pair<String, FirebaseFirestore> {
        val uid = currentAuthenticatedUidOrNull()
            ?: throw IllegalStateException("Authentication required before accessing Firestore")
        val fs = firestoreOrNull()
            ?: throw IllegalStateException("Firestore instance unavailable")
        return uid to fs
    }

    private fun userRoot(fs: FirebaseFirestore, uid: String) = fs.collection("users").document(uid)

    suspend fun performFullSync(user: CloudUser): SyncExecutionResult = withContext(Dispatchers.IO) {
        try {
            val (uid, fs) = requireAuthenticatedContext()
            if (uid != user.uid) {
                return@withContext SyncExecutionResult.Failure(
                    FirestoreErrorUi.PermissionDenied("Authenticated user mismatch")
                )
            }
            val nowMs = System.currentTimeMillis()
            ensureUserProfile(fs, user, nowMs)
            syncPreferencesBidirectional(fs, uid, nowMs)
            syncWatchlistBidirectional(fs, uid, nowMs)
            syncWatchlistGroupsBidirectional(fs, uid, nowMs)
            syncDrawingsBidirectional(fs, uid, nowMs)
            syncPineScriptsBidirectional(fs, uid, nowMs)
            syncAlertRulesBidirectional(fs, uid, nowMs)
            syncCustomProvidersBidirectional(fs, uid, nowMs)

            val doneMs = System.currentTimeMillis()
            prefsStore.setCloudLastSyncedAtMs(doneMs)
            SyncExecutionResult.Success(doneMs)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            SyncExecutionResult.Failure(FirestoreSyncModels.handleFirestoreError(TAG, e))
        }
    }

    private suspend fun ensureUserProfile(fs: FirebaseFirestore, user: CloudUser, nowMs: Long) {
        val ref = userRoot(fs, user.uid)
        val snap = ref.get().await()
        if (snap.exists()) {
            ref.update(FirestoreSyncModels.userProfileToUpdateMap(nowMs)).await()
        } else {
            ref.set(
                FirestoreSyncModels.userProfileToCreateMap(
                    uid = user.uid,
                    email = user.email,
                    displayName = user.displayName,
                    syncAtMs = nowMs
                )
            ).await()
        }
    }

    private suspend fun syncPreferencesBidirectional(fs: FirebaseFirestore, uid: String, nowMs: Long) {
        val localPrefs = prefsStore.prefsFlow.first()
        val localMeta = prefsStore.cloudSyncLocalFlow.first()
        val ref = userRoot(fs, uid).collection("sync_docs").document("preferences")
        val snap = ref.get().await()
        val remotePair = FirestoreSyncModels.prefsFromDoc(snap, localPrefs)

        if (remotePair == null) {
            val pushTs = localMeta.prefsUpdatedAtMs.takeIf { it > 0L } ?: nowMs
            ref.set(FirestoreSyncModels.prefsToMap(uid, localPrefs, pushTs)).await()
            if (localMeta.prefsUpdatedAtMs == 0L) prefsStore.bumpCloudPrefsUpdatedAtMs(pushTs)
            return
        }

        val (remotePrefs, remoteUpdatedAt) = remotePair
        val localUpdatedAt = localMeta.prefsUpdatedAtMs
        when {
            remoteUpdatedAt > localUpdatedAt -> applyRemotePreferences(remotePrefs, remoteUpdatedAt)
            localUpdatedAt > remoteUpdatedAt ->
                ref.set(FirestoreSyncModels.prefsToMap(uid, localPrefs, localUpdatedAt)).await()
        }
    }

    private suspend fun syncWatchlistBidirectional(fs: FirebaseFirestore, uid: String, nowMs: Long) {
        val col = userRoot(fs, uid).collection(CloudSyncMetadataStore.COL_WATCHLIST)
        val remoteDocs = col.get().await().documents
        val remoteMap = HashMap<String, FirestoreSyncModels.SyncedWatchlistItem>(remoteDocs.size)
        for (doc in remoteDocs) {
            FirestoreSyncModels.watchlistItemFromDoc(doc)?.let { remoteMap[doc.id] = it }
        }

        val localItems = db.watchlistDao().getAll()
        val localByDocId = localItems.associateBy { FirestoreSyncModels.watchlistDocId(it.exchange, it.symbol) }

        for ((docId, remote) in remoteMap) {
            val local = localByDocId[docId]
            val localDelAt = metaStore.getDeletedAt(CloudSyncMetadataStore.COL_WATCHLIST, docId)
            val localUpdAt = metaStore.getUpdatedAt(CloudSyncMetadataStore.COL_WATCHLIST, docId)
            if (remote.deleted) {
                if (local != null && remote.updatedAtMs >= localUpdAt) {
                    applyingRemoteBlock { db.watchlistDao().deleteSymbol(local.exchange, local.symbol) }
                    metaStore.markDeleted(CloudSyncMetadataStore.COL_WATCHLIST, docId, remote.updatedAtMs)
                }
            } else if (remote.updatedAtMs > localDelAt && remote.updatedAtMs > localUpdAt) {
                if (local != remote.entity) {
                    applyingRemoteBlock { db.watchlistDao().upsert(remote.entity) }
                }
                metaStore.markWatchlistModified(docId, remote.updatedAtMs)
            }
        }

        for (item in localItems) {
            val docId = FirestoreSyncModels.watchlistDocId(item.exchange, item.symbol)
            val shouldSync = item.isFavorite || item.sortOrder >= 200 ||
                metaStore.isWatchlistModified(docId) || remoteMap.containsKey(docId)
            if (!shouldSync) continue
            val remote = remoteMap[docId]
            val localUpdAt = metaStore.getUpdatedAt(CloudSyncMetadataStore.COL_WATCHLIST, docId)
                .let { if (it > 0L) it else nowMs }
            if (remote == null || (!remote.deleted && localUpdAt > remote.updatedAtMs)) {
                col.document(docId).set(
                    FirestoreSyncModels.watchlistItemToMap(uid, item, deleted = false, updatedAtMs = localUpdAt)
                ).await()
                metaStore.markWatchlistModified(docId, localUpdAt)
            }
        }
    }

    private suspend fun syncWatchlistGroupsBidirectional(fs: FirebaseFirestore, uid: String, nowMs: Long) {
        val col = userRoot(fs, uid).collection(CloudSyncMetadataStore.COL_GROUPS)
        val remoteDocs = col.get().await().documents
        val remoteMap = HashMap<String, FirestoreSyncModels.SyncedWatchlistGroup>(remoteDocs.size)
        for (doc in remoteDocs) {
            FirestoreSyncModels.watchlistGroupFromDoc(doc)?.let { remoteMap[doc.id] = it }
        }

        val groupDao = db.watchlistGroupDao()
        val localGroups = groupDao.getGroups()
        val localById = localGroups.associateBy { it.id }

        for ((docId, remote) in remoteMap) {
            val local = localById[docId]
            val localDelAt = metaStore.getDeletedAt(CloudSyncMetadataStore.COL_GROUPS, docId)
            val localUpdAt = metaStore.getUpdatedAt(CloudSyncMetadataStore.COL_GROUPS, docId)
            if (remote.deleted) {
                if (local != null && remote.updatedAtMs >= localUpdAt) {
                    applyingRemoteBlock {
                        groupDao.deleteGroupItems(docId)
                        groupDao.deleteGroup(docId)
                    }
                    metaStore.markDeleted(CloudSyncMetadataStore.COL_GROUPS, docId, remote.updatedAtMs)
                }
            } else if (remote.updatedAtMs > localDelAt && remote.updatedAtMs > localUpdAt) {
                applyingRemoteBlock {
                    groupDao.upsertGroup(remote.group)
                    groupDao.replaceGroupOrder(docId, remote.items)
                }
                metaStore.setUpdatedAt(CloudSyncMetadataStore.COL_GROUPS, docId, remote.updatedAtMs)
            }
        }

        for (group in localGroups) {
            val docId = FirestoreSyncModels.safeDocId(group.id)
            val remote = remoteMap[docId]
            val localUpdAt = metaStore.getUpdatedAt(CloudSyncMetadataStore.COL_GROUPS, docId)
            val pushTs = if (localUpdAt > 0L) localUpdAt else nowMs
            if (remote == null || (localUpdAt > remote.updatedAtMs)) {
                val items = groupDao.getItemsForGroup(group.id)
                col.document(docId).set(
                    FirestoreSyncModels.watchlistGroupToMap(uid, group, items, deleted = false, updatedAtMs = pushTs)
                ).await()
                metaStore.setUpdatedAt(CloudSyncMetadataStore.COL_GROUPS, docId, pushTs)
            }
        }
    }

    private suspend fun syncDrawingsBidirectional(fs: FirebaseFirestore, uid: String, nowMs: Long) {
        val col = userRoot(fs, uid).collection(CloudSyncMetadataStore.COL_DRAWINGS)
        val remoteDocs = col.get().await().documents
        val remoteMap = HashMap<String, FirestoreSyncModels.SyncedDrawing>(remoteDocs.size)
        for (doc in remoteDocs) {
            FirestoreSyncModels.drawingFromDoc(doc)?.let { remoteMap[doc.id] = it }
        }

        val localDrawings = db.drawingDao().getAll()
        val localById = localDrawings.associateBy { FirestoreSyncModels.safeDocId(it.id) }

        for ((docId, remote) in remoteMap) {
            val local = localById[docId]
            val localDelAt = metaStore.getDeletedAt(CloudSyncMetadataStore.COL_DRAWINGS, docId)
            val localUpdAt = metaStore.getUpdatedAt(CloudSyncMetadataStore.COL_DRAWINGS, docId)
                .let { if (it > 0L) it else local?.createdAtMs ?: 0L }
            if (remote.deleted) {
                if (local != null && remote.updatedAtMs >= localUpdAt) {
                    applyingRemoteBlock { db.drawingDao().deleteById(local.id) }
                    metaStore.markDeleted(CloudSyncMetadataStore.COL_DRAWINGS, docId, remote.updatedAtMs)
                }
            } else if (remote.updatedAtMs > localDelAt && (local == null || remote.updatedAtMs > localUpdAt)) {
                applyingRemoteBlock { db.drawingDao().upsert(remote.entity) }
                metaStore.setUpdatedAt(CloudSyncMetadataStore.COL_DRAWINGS, docId, remote.updatedAtMs)
            }
        }

        for (d in localDrawings) {
            val docId = FirestoreSyncModels.safeDocId(d.id)
            val remote = remoteMap[docId]
            val localUpdAt = metaStore.getUpdatedAt(CloudSyncMetadataStore.COL_DRAWINGS, docId)
                .let { if (it > 0L) it else d.createdAtMs.coerceAtLeast(nowMs) }
            if (remote == null || (localUpdAt > remote.updatedAtMs)) {
                col.document(docId).set(
                    FirestoreSyncModels.drawingToMap(uid, d, deleted = false, updatedAtMs = localUpdAt)
                ).await()
                metaStore.setUpdatedAt(CloudSyncMetadataStore.COL_DRAWINGS, docId, localUpdAt)
            }
        }
    }

    private suspend fun syncPineScriptsBidirectional(fs: FirebaseFirestore, uid: String, nowMs: Long) {
        val col = userRoot(fs, uid).collection(CloudSyncMetadataStore.COL_SCRIPTS)
        val remoteDocs = col.get().await().documents
        val remoteMap = HashMap<String, FirestoreSyncModels.SyncedPineScript>(remoteDocs.size)
        for (doc in remoteDocs) {
            FirestoreSyncModels.pineScriptFromDoc(doc)?.let { remoteMap[doc.id] = it }
        }

        val localScripts = db.pineScriptDao().getAll()
        val localById = localScripts.associateBy { FirestoreSyncModels.safeDocId(it.id) }

        for ((docId, remote) in remoteMap) {
            val local = localById[docId]
            val localDelAt = metaStore.getDeletedAt(CloudSyncMetadataStore.COL_SCRIPTS, docId)
            val localUpdAt = metaStore.getUpdatedAt(CloudSyncMetadataStore.COL_SCRIPTS, docId)
                .let { if (it > 0L) it else if (local != null && !local.isBuiltIn) local.updatedAtMs else 0L }
            if (remote.deleted) {
                if (local != null && !local.isBuiltIn && remote.updatedAtMs >= localUpdAt) {
                    applyingRemoteBlock { db.pineScriptDao().deleteCustomScript(local.id) }
                    metaStore.markDeleted(CloudSyncMetadataStore.COL_SCRIPTS, docId, remote.updatedAtMs)
                }
            } else if (remote.updatedAtMs > localDelAt && remote.updatedAtMs > localUpdAt) {
                applyingRemoteBlock {
                    if (remote.entity.isBuiltIn && local != null) {
                        db.pineScriptDao().upsert(
                            local.copy(
                                isActive = remote.entity.isActive,
                                inputOverridesJson = remote.entity.inputOverridesJson,
                                updatedAtMs = remote.updatedAtMs
                            )
                        )
                    } else if (!remote.entity.isBuiltIn) {
                        db.pineScriptDao().upsert(remote.entity)
                    }
                }
                metaStore.setUpdatedAt(CloudSyncMetadataStore.COL_SCRIPTS, docId, remote.updatedAtMs)
            }
        }

        for (s in localScripts) {
            val docId = FirestoreSyncModels.safeDocId(s.id)
            val remote = remoteMap[docId]
            val localUpdAt = metaStore.getUpdatedAt(CloudSyncMetadataStore.COL_SCRIPTS, docId)
                .let { if (it > 0L) it else if (s.isBuiltIn) 0L else s.updatedAtMs.coerceAtLeast(nowMs) }
            val shouldPush = (remote == null && (!s.isBuiltIn || localUpdAt > 0L)) ||
                (remote != null && localUpdAt > remote.updatedAtMs)
            if (shouldPush) {
                val pushTs = localUpdAt.takeIf { it > 0L } ?: nowMs
                col.document(docId).set(
                    FirestoreSyncModels.pineScriptToMap(uid, s, deleted = false, updatedAtMs = pushTs)
                ).await()
                metaStore.setUpdatedAt(CloudSyncMetadataStore.COL_SCRIPTS, docId, pushTs)
            }
        }
    }

    private suspend fun syncAlertRulesBidirectional(fs: FirebaseFirestore, uid: String, nowMs: Long) {
        val col = userRoot(fs, uid).collection(CloudSyncMetadataStore.COL_ALERTS)
        val remoteDocs = col.get().await().documents
        val remoteMap = HashMap<String, FirestoreSyncModels.SyncedAlertRule>(remoteDocs.size)
        for (doc in remoteDocs) {
            FirestoreSyncModels.alertRuleFromDoc(doc)?.let { remoteMap[doc.id] = it }
        }

        val localRules = db.alertDao().getAllRules()
        val localByDocId = localRules.associateBy { FirestoreSyncModels.alertRuleDocId(it) }

        for ((docId, remote) in remoteMap) {
            val local = localByDocId[docId]
            val localDelAt = metaStore.getDeletedAt(CloudSyncMetadataStore.COL_ALERTS, docId)
            val localUpdAt = metaStore.getUpdatedAt(CloudSyncMetadataStore.COL_ALERTS, docId)
                .let { if (it > 0L) it else local?.createdAtMs ?: 0L }
            if (remote.deleted) {
                if (local != null && remote.updatedAtMs >= localUpdAt) {
                    applyingRemoteBlock { db.alertDao().deleteRule(local.id) }
                    AlertDispatcher.markRulesMutated()
                    metaStore.markDeleted(CloudSyncMetadataStore.COL_ALERTS, docId, remote.updatedAtMs)
                }
            } else if (remote.updatedAtMs > localDelAt && (local == null || remote.updatedAtMs > localUpdAt)) {
                applyingRemoteBlock {
                    db.alertDao().upsertRule(
                        if (local != null) {
                            remote.entity.copy(id = local.id, lastTriggeredAtMs = local.lastTriggeredAtMs)
                        } else {
                            remote.entity
                        }
                    )
                }
                AlertDispatcher.markRulesMutated()
                metaStore.setUpdatedAt(CloudSyncMetadataStore.COL_ALERTS, docId, remote.updatedAtMs)
            }
        }

        for (rule in localRules) {
            val docId = FirestoreSyncModels.alertRuleDocId(rule)
            val remote = remoteMap[docId]
            val localUpdAt = metaStore.getUpdatedAt(CloudSyncMetadataStore.COL_ALERTS, docId)
                .let { if (it > 0L) it else rule.createdAtMs.coerceAtLeast(nowMs) }
            if (remote == null || localUpdAt > remote.updatedAtMs) {
                col.document(docId).set(
                    FirestoreSyncModels.alertRuleToMap(uid, rule, deleted = false, updatedAtMs = localUpdAt)
                ).await()
                metaStore.setUpdatedAt(CloudSyncMetadataStore.COL_ALERTS, docId, localUpdAt)
            }
        }
    }

    private suspend fun syncCustomProvidersBidirectional(fs: FirebaseFirestore, uid: String, nowMs: Long) {
        val col = userRoot(fs, uid).collection(CloudSyncMetadataStore.COL_PROVIDERS)
        val remoteDocs = col.get().await().documents
        val remoteMap = HashMap<String, FirestoreSyncModels.SyncedCustomProvider>(remoteDocs.size)
        for (doc in remoteDocs) {
            FirestoreSyncModels.customProviderFromDoc(doc)?.let { remoteMap[doc.id] = it }
        }

        val localProviders = db.customProviderDao().getAll()
        val localById = localProviders.associateBy { FirestoreSyncModels.safeDocId(it.providerId) }

        for ((docId, remote) in remoteMap) {
            val local = localById[docId]
            val localDelAt = metaStore.getDeletedAt(CloudSyncMetadataStore.COL_PROVIDERS, docId)
            val localUpdAt = metaStore.getUpdatedAt(CloudSyncMetadataStore.COL_PROVIDERS, docId)
                .let { if (it > 0L) it else local?.createdAtMs ?: 0L }
            if (remote.deleted) {
                if (local != null && remote.updatedAtMs >= localUpdAt) {
                    applyingRemoteBlock { db.customProviderDao().deleteById(local.providerId) }
                    metaStore.markDeleted(CloudSyncMetadataStore.COL_PROVIDERS, docId, remote.updatedAtMs)
                }
            } else if (remote.updatedAtMs > localDelAt && (local == null || remote.updatedAtMs > localUpdAt)) {
                applyingRemoteBlock { db.customProviderDao().upsert(remote.entity) }
                metaStore.setUpdatedAt(CloudSyncMetadataStore.COL_PROVIDERS, docId, remote.updatedAtMs)
            }
        }

        for (provider in localProviders) {
            val docId = FirestoreSyncModels.safeDocId(provider.providerId)
            val remote = remoteMap[docId]
            val localUpdAt = metaStore.getUpdatedAt(CloudSyncMetadataStore.COL_PROVIDERS, docId)
                .let { if (it > 0L) it else provider.createdAtMs.coerceAtLeast(nowMs) }
            if (remote == null || localUpdAt > remote.updatedAtMs) {
                val payload = FirestoreSyncModels.customProviderToMap(uid, provider, deleted = false, updatedAtMs = localUpdAt)
                if (payload != null) {
                    col.document(docId).set(payload).await()
                    metaStore.setUpdatedAt(CloudSyncMetadataStore.COL_PROVIDERS, docId, localUpdAt)
                }
            }
        }
    }

    fun observeRealtimeSync(uid: String): Flow<FirestoreErrorUi?> = callbackFlow {
        val currentUid = currentAuthenticatedUidOrNull()
        val fs = firestoreOrNull()
        if (currentUid == null || currentUid != uid || fs == null) {
            close()
            return@callbackFlow
        }

        val root = userRoot(fs, uid)
        val scope = this
        val registrations = listOf(
            root.collection("sync_docs").document("preferences")
                .addSnapshotListener(MetadataChanges.EXCLUDE) { snap, err ->
                    if (err != null) {
                        trySend(FirestoreSyncModels.handleFirestoreError(TAG, err))
                        return@addSnapshotListener
                    }
                    if (snap != null && !snap.metadata.hasPendingWrites()) {
                        handleRealtimePrefs(scope, snap)
                    }
                },
            listenCollection(
                scope = scope,
                ref = root.collection(CloudSyncMetadataStore.COL_WATCHLIST),
                onError = { trySend(it) },
                onDocs = { snap -> handleRealtimeWatchlist(snap) }
            ),
            listenCollection(
                scope = scope,
                ref = root.collection(CloudSyncMetadataStore.COL_GROUPS),
                onError = { trySend(it) },
                onDocs = { snap -> handleRealtimeGroups(snap) }
            ),
            listenCollection(
                scope = scope,
                ref = root.collection(CloudSyncMetadataStore.COL_DRAWINGS),
                onError = { trySend(it) },
                onDocs = { snap -> handleRealtimeDrawings(snap) }
            ),
            listenCollection(
                scope = scope,
                ref = root.collection(CloudSyncMetadataStore.COL_SCRIPTS),
                onError = { trySend(it) },
                onDocs = { snap -> handleRealtimeScripts(snap) }
            ),
            listenCollection(
                scope = scope,
                ref = root.collection(CloudSyncMetadataStore.COL_ALERTS),
                onError = { trySend(it) },
                onDocs = { snap -> handleRealtimeAlerts(snap) }
            ),
            listenCollection(
                scope = scope,
                ref = root.collection(CloudSyncMetadataStore.COL_PROVIDERS),
                onError = { trySend(it) },
                onDocs = { snap -> handleRealtimeProviders(snap) }
            )
        )
        awaitClose { registrations.forEach { it.remove() } }
    }

    private fun listenCollection(
        scope: kotlinx.coroutines.CoroutineScope,
        ref: com.google.firebase.firestore.CollectionReference,
        onError: (FirestoreErrorUi) -> Unit,
        onDocs: suspend (QuerySnapshot) -> Unit
    ) = ref.addSnapshotListener(MetadataChanges.EXCLUDE) { snap, err ->
        if (err != null) {
            onError(FirestoreSyncModels.handleFirestoreError(TAG, err))
            return@addSnapshotListener
        }
        if (snap != null && !snap.metadata.hasPendingWrites()) {
            scope.launchSafe { onDocs(snap) }
        }
    }

    private fun kotlinx.coroutines.CoroutineScope.launchSafe(block: suspend () -> Unit) {
        launch(
            Dispatchers.IO + kotlinx.coroutines.CoroutineExceptionHandler { _, e ->
                if (BuildConfig.DEBUG) {
                    Log.w(TAG, "Realtime sync apply error", e)
                } else {
                    Log.w(TAG, "Realtime sync apply error [${e.javaClass.simpleName}]")
                }
            }
        ) {
            block()
        }
    }

    private fun handleRealtimePrefs(scope: kotlinx.coroutines.CoroutineScope, snap: DocumentSnapshot) {
        if (!snap.exists()) return
        scope.launchSafe {
            val localPrefs = prefsStore.prefsFlow.first()
            val localMeta = prefsStore.cloudSyncLocalFlow.first()
            val pair = FirestoreSyncModels.prefsFromDoc(snap, localPrefs) ?: return@launchSafe
            val (remotePrefs, remoteTs) = pair
            if (remoteTs > localMeta.prefsUpdatedAtMs) {
                applyRemotePreferences(remotePrefs, remoteTs)
                prefsStore.setCloudLastSyncedAtMs(System.currentTimeMillis())
            }
        }
    }

    private suspend fun handleRealtimeWatchlist(snap: QuerySnapshot) {
        for (doc in snap.documents) {
            val item = FirestoreSyncModels.watchlistItemFromDoc(doc) ?: continue
            val localUpd = metaStore.getUpdatedAt(CloudSyncMetadataStore.COL_WATCHLIST, doc.id)
            if (item.updatedAtMs <= localUpd) continue
            applyingRemoteBlock {
                if (item.deleted) db.watchlistDao().deleteSymbol(item.entity.exchange, item.entity.symbol)
                else db.watchlistDao().upsert(item.entity)
            }
            if (item.deleted) metaStore.markDeleted(CloudSyncMetadataStore.COL_WATCHLIST, doc.id, item.updatedAtMs)
            else metaStore.markWatchlistModified(doc.id, item.updatedAtMs)
        }
    }

    private suspend fun handleRealtimeGroups(snap: QuerySnapshot) {
        val groupDao = db.watchlistGroupDao()
        for (doc in snap.documents) {
            val grp = FirestoreSyncModels.watchlistGroupFromDoc(doc) ?: continue
            val localUpd = metaStore.getUpdatedAt(CloudSyncMetadataStore.COL_GROUPS, doc.id)
            if (grp.updatedAtMs <= localUpd) continue
            applyingRemoteBlock {
                if (grp.deleted) {
                    groupDao.deleteGroupItems(doc.id)
                    groupDao.deleteGroup(doc.id)
                } else {
                    groupDao.upsertGroup(grp.group)
                    groupDao.replaceGroupOrder(doc.id, grp.items)
                }
            }
            if (grp.deleted) metaStore.markDeleted(CloudSyncMetadataStore.COL_GROUPS, doc.id, grp.updatedAtMs)
            else metaStore.setUpdatedAt(CloudSyncMetadataStore.COL_GROUPS, doc.id, grp.updatedAtMs)
        }
    }

    private suspend fun handleRealtimeDrawings(snap: QuerySnapshot) {
        for (doc in snap.documents) {
            val d = FirestoreSyncModels.drawingFromDoc(doc) ?: continue
            val localUpd = metaStore.getUpdatedAt(CloudSyncMetadataStore.COL_DRAWINGS, doc.id)
            if (d.updatedAtMs <= localUpd) continue
            applyingRemoteBlock {
                if (d.deleted) db.drawingDao().deleteById(d.entity.id)
                else db.drawingDao().upsert(d.entity)
            }
            if (d.deleted) metaStore.markDeleted(CloudSyncMetadataStore.COL_DRAWINGS, doc.id, d.updatedAtMs)
            else metaStore.setUpdatedAt(CloudSyncMetadataStore.COL_DRAWINGS, doc.id, d.updatedAtMs)
        }
    }

    private suspend fun handleRealtimeScripts(snap: QuerySnapshot) {
        val localScripts = db.pineScriptDao().getAll().associateBy { it.id }
        for (doc in snap.documents) {
            val s = FirestoreSyncModels.pineScriptFromDoc(doc) ?: continue
            val localUpd = metaStore.getUpdatedAt(CloudSyncMetadataStore.COL_SCRIPTS, doc.id)
            if (s.updatedAtMs <= localUpd) continue
            applyingRemoteBlock {
                val existing = localScripts[doc.id]
                if (s.deleted) {
                    if (existing != null && !existing.isBuiltIn) db.pineScriptDao().deleteCustomScript(existing.id)
                } else if (s.entity.isBuiltIn && existing != null) {
                    db.pineScriptDao().upsert(
                        existing.copy(
                            isActive = s.entity.isActive,
                            inputOverridesJson = s.entity.inputOverridesJson,
                            updatedAtMs = s.updatedAtMs
                        )
                    )
                } else if (!s.entity.isBuiltIn) {
                    db.pineScriptDao().upsert(s.entity)
                }
            }
            if (s.deleted) metaStore.markDeleted(CloudSyncMetadataStore.COL_SCRIPTS, doc.id, s.updatedAtMs)
            else metaStore.setUpdatedAt(CloudSyncMetadataStore.COL_SCRIPTS, doc.id, s.updatedAtMs)
        }
    }

    private suspend fun handleRealtimeAlerts(snap: QuerySnapshot) {
        val localByDocId = db.alertDao().getAllRules().associateBy { FirestoreSyncModels.alertRuleDocId(it) }
        for (doc in snap.documents) {
            val r = FirestoreSyncModels.alertRuleFromDoc(doc) ?: continue
            val localUpd = metaStore.getUpdatedAt(CloudSyncMetadataStore.COL_ALERTS, doc.id)
            if (r.updatedAtMs <= localUpd) continue
            val existing = localByDocId[doc.id]
            applyingRemoteBlock {
                if (r.deleted) {
                    if (existing != null) db.alertDao().deleteRule(existing.id)
                } else {
                    db.alertDao().upsertRule(
                        if (existing != null) r.entity.copy(id = existing.id, lastTriggeredAtMs = existing.lastTriggeredAtMs)
                        else r.entity
                    )
                }
            }
            AlertDispatcher.markRulesMutated()
            if (r.deleted) metaStore.markDeleted(CloudSyncMetadataStore.COL_ALERTS, doc.id, r.updatedAtMs)
            else metaStore.setUpdatedAt(CloudSyncMetadataStore.COL_ALERTS, doc.id, r.updatedAtMs)
        }
    }

    private suspend fun handleRealtimeProviders(snap: QuerySnapshot) {
        for (doc in snap.documents) {
            val p = FirestoreSyncModels.customProviderFromDoc(doc) ?: continue
            val localUpd = metaStore.getUpdatedAt(CloudSyncMetadataStore.COL_PROVIDERS, doc.id)
            if (p.updatedAtMs <= localUpd) continue
            applyingRemoteBlock {
                if (p.deleted) db.customProviderDao().deleteById(p.entity.providerId)
                else db.customProviderDao().upsert(p.entity)
            }
            if (p.deleted) metaStore.markDeleted(CloudSyncMetadataStore.COL_PROVIDERS, doc.id, p.updatedAtMs)
            else metaStore.setUpdatedAt(CloudSyncMetadataStore.COL_PROVIDERS, doc.id, p.updatedAtMs)
        }
    }

    // ── Incremental Pushes (Strictly Authenticated) ──

    suspend fun pushPreferences(prefs: AppPrefs, updatedAtMs: Long): SyncExecutionResult? {
        if (applyingRemote.get()) return null
        val uid = currentAuthenticatedUidOrNull() ?: return null
        val fs = firestoreOrNull() ?: return null
        val sig = prefs.hashCode().toString()
        if (lastSignatures["prefs"] == sig) return null
        return try {
            userRoot(fs, uid).collection("sync_docs").document("preferences")
                .set(FirestoreSyncModels.prefsToMap(uid, prefs, updatedAtMs))
                .await()
            lastSignatures["prefs"] = sig
            val doneMs = System.currentTimeMillis()
            prefsStore.setCloudLastSyncedAtMs(doneMs)
            SyncExecutionResult.Success(doneMs)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            SyncExecutionResult.Failure(FirestoreSyncModels.handleFirestoreError(TAG, e))
        }
    }

    suspend fun pushDrawing(entity: ChartDrawingEntity, deleted: Boolean = false) {
        val docId = FirestoreSyncModels.safeDocId(entity.id)
        val ts = System.currentTimeMillis()
        if (deleted) metaStore.markDeleted(CloudSyncMetadataStore.COL_DRAWINGS, docId, ts)
        else metaStore.setUpdatedAt(CloudSyncMetadataStore.COL_DRAWINGS, docId, ts)
        if (applyingRemote.get()) return
        val uid = currentAuthenticatedUidOrNull() ?: return
        val fs = firestoreOrNull() ?: return
        runCatching {
            userRoot(fs, uid).collection(CloudSyncMetadataStore.COL_DRAWINGS).document(docId)
                .set(FirestoreSyncModels.drawingToMap(uid, entity, deleted = deleted, updatedAtMs = ts))
                .await()
        }.onFailure { if (it is CancellationException) throw it else FirestoreSyncModels.handleFirestoreError(TAG, it) }
    }

    suspend fun pushPineScript(entity: PineScriptEntity, deleted: Boolean = false) {
        val docId = FirestoreSyncModels.safeDocId(entity.id)
        val ts = System.currentTimeMillis()
        if (deleted) metaStore.markDeleted(CloudSyncMetadataStore.COL_SCRIPTS, docId, ts)
        else metaStore.setUpdatedAt(CloudSyncMetadataStore.COL_SCRIPTS, docId, ts)
        if (applyingRemote.get()) return
        val uid = currentAuthenticatedUidOrNull() ?: return
        val fs = firestoreOrNull() ?: return
        runCatching {
            userRoot(fs, uid).collection(CloudSyncMetadataStore.COL_SCRIPTS).document(docId)
                .set(FirestoreSyncModels.pineScriptToMap(uid, entity, deleted = deleted, updatedAtMs = ts))
                .await()
        }.onFailure { if (it is CancellationException) throw it else FirestoreSyncModels.handleFirestoreError(TAG, it) }
    }

    suspend fun pushWatchlistItem(entity: WatchlistEntity, deleted: Boolean = false) {
        val docId = FirestoreSyncModels.watchlistDocId(entity.exchange, entity.symbol)
        val ts = System.currentTimeMillis()
        if (deleted) metaStore.markDeleted(CloudSyncMetadataStore.COL_WATCHLIST, docId, ts)
        else metaStore.markWatchlistModified(docId, ts)
        if (applyingRemote.get()) return
        val uid = currentAuthenticatedUidOrNull() ?: return
        val fs = firestoreOrNull() ?: return
        runCatching {
            userRoot(fs, uid).collection(CloudSyncMetadataStore.COL_WATCHLIST).document(docId)
                .set(FirestoreSyncModels.watchlistItemToMap(uid, entity, deleted = deleted, updatedAtMs = ts))
                .await()
        }.onFailure { if (it is CancellationException) throw it else FirestoreSyncModels.handleFirestoreError(TAG, it) }
    }

    suspend fun pushWatchlistGroup(
        group: WatchlistGroupEntity,
        items: List<WatchlistGroupItemEntity>,
        deleted: Boolean = false
    ) {
        val docId = FirestoreSyncModels.safeDocId(group.id)
        val ts = System.currentTimeMillis()
        if (deleted) metaStore.markDeleted(CloudSyncMetadataStore.COL_GROUPS, docId, ts)
        else metaStore.setUpdatedAt(CloudSyncMetadataStore.COL_GROUPS, docId, ts)
        if (applyingRemote.get()) return
        val uid = currentAuthenticatedUidOrNull() ?: return
        val fs = firestoreOrNull() ?: return
        runCatching {
            userRoot(fs, uid).collection(CloudSyncMetadataStore.COL_GROUPS).document(docId)
                .set(FirestoreSyncModels.watchlistGroupToMap(uid, group, items, deleted = deleted, updatedAtMs = ts))
                .await()
        }.onFailure { if (it is CancellationException) throw it else FirestoreSyncModels.handleFirestoreError(TAG, it) }
    }

    suspend fun pushAlertRule(entity: AlertRuleEntity, deleted: Boolean = false) {
        val docId = FirestoreSyncModels.alertRuleDocId(entity)
        val ts = System.currentTimeMillis()
        if (deleted) metaStore.markDeleted(CloudSyncMetadataStore.COL_ALERTS, docId, ts)
        else metaStore.setUpdatedAt(CloudSyncMetadataStore.COL_ALERTS, docId, ts)
        if (applyingRemote.get()) return
        val uid = currentAuthenticatedUidOrNull() ?: return
        val fs = firestoreOrNull() ?: return
        runCatching {
            userRoot(fs, uid).collection(CloudSyncMetadataStore.COL_ALERTS).document(docId)
                .set(FirestoreSyncModels.alertRuleToMap(uid, entity, deleted = deleted, updatedAtMs = ts))
                .await()
        }.onFailure { if (it is CancellationException) throw it else FirestoreSyncModels.handleFirestoreError(TAG, it) }
    }

    suspend fun pushCustomProvider(entity: CustomProviderEntity, deleted: Boolean = false) {
        val docId = FirestoreSyncModels.safeDocId(entity.providerId)
        val ts = System.currentTimeMillis()
        if (deleted) metaStore.markDeleted(CloudSyncMetadataStore.COL_PROVIDERS, docId, ts)
        else metaStore.setUpdatedAt(CloudSyncMetadataStore.COL_PROVIDERS, docId, ts)
        if (applyingRemote.get()) return
        val uid = currentAuthenticatedUidOrNull() ?: return
        val fs = firestoreOrNull() ?: return
        val payload = FirestoreSyncModels.customProviderToMap(uid, entity, deleted = deleted, updatedAtMs = ts) ?: return
        runCatching {
            userRoot(fs, uid).collection(CloudSyncMetadataStore.COL_PROVIDERS).document(docId)
                .set(payload)
                .await()
        }.onFailure { if (it is CancellationException) throw it else FirestoreSyncModels.handleFirestoreError(TAG, it) }
    }

    private suspend fun applyRemotePreferences(remote: AppPrefs, updatedAtMs: Long) {
        applyingRemoteBlock {
            prefsStore.restoreFromCloud(remote, updatedAtMs)
        }
    }

    private suspend inline fun applyingRemoteBlock(block: suspend () -> Unit) {
        applyingRemote.set(true)
        try {
            block()
        } finally {
            applyingRemote.set(false)
        }
    }

    companion object {
        private const val TAG = "CloudSyncRepository"
    }
}
