package com.example.data.repository

import androidx.room.withTransaction
import com.example.data.local.HearthsteadDatabase
import com.example.data.local.HouseholdPreferencesStore
import com.example.data.model.ColoradoSeason
import com.example.data.model.HomeSystemEntity
import com.example.data.model.HouseFloor
import com.example.data.model.HouseholdTaskEntity
import com.example.data.model.PartnerRole
import com.example.data.model.ServiceLogEntity
import com.example.data.model.SupplyCategory
import com.example.data.model.SupplyItemEntity
import com.example.data.model.SystemCondition
import com.example.data.model.TaskCategory
import com.example.data.model.TaskCompletionEventEntity
import com.example.data.model.ToddlerChoreEntity
import com.example.data.remote.HearthsteadSyncClient
import com.example.data.remote.RemoteCompletionEvent
import com.example.data.remote.RemoteHomeSystem
import com.example.data.remote.RemoteHouseholdTask
import com.example.data.remote.RemoteServiceLog
import com.example.data.remote.RemoteSettingsPatch
import com.example.data.remote.RemoteSupplyItem
import com.example.data.remote.RemoteToddlerChore
import com.example.data.remote.SyncPullPayload
import com.example.data.remote.SyncPushPayload
import com.example.data.remote.SyncRequest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

sealed interface SyncUiStatus {
    data object LocalOnly : SyncUiStatus
    data object Syncing : SyncUiStatus
    data class Synced(val lastSyncedAtMs: Long, val serverRevision: Long) : SyncUiStatus
    data class MaintenanceOffline(val pendingCount: Int, val message: String) : SyncUiStatus
    data class OfflinePending(val pendingCount: Int, val message: String) : SyncUiStatus
    data class AuthError(val message: String) : SyncUiStatus
}

class SyncEngine(
    private val database: HearthsteadDatabase,
    private val preferencesStore: HouseholdPreferencesStore
) {
    private val syncMutex = Mutex()
    private val _status = MutableStateFlow<SyncUiStatus>(SyncUiStatus.LocalOnly)
    val status: StateFlow<SyncUiStatus> = _status.asStateFlow()

    private val systemDao = database.homeSystemDao()
    private val taskDao = database.householdTaskDao()
    private val logDao = database.serviceLogDao()
    private val toddlerDao = database.toddlerChoreDao()
    private val completionDao = database.taskCompletionDao()
    private val supplyDao = database.supplyItemDao()

    suspend fun countPendingChanges(): Int = withContext(Dispatchers.IO) {
        systemDao.countDirtySystems() +
            taskDao.countDirtyTasks() +
            logDao.countDirtyLogs() +
            toddlerDao.countDirtyToddlerChores() +
            completionDao.countDirtyEvents() +
            supplyDao.countDirtySupplies()
    }

    /**
     * Authenticates a per-user secret key against the self-hosted server's /api/v1/auth/whoami,
     * saves connection details, and pulls the server's authoritative master catalog without
     * pushing local offline starter rows.
     */
    suspend fun verifyAndConnect(rawServerUrl: String, rawApiKey: String): Result<String> = withContext(Dispatchers.IO) {
        val urlResult = HearthsteadSyncClient.normalizeAndValidateServerUrl(rawServerUrl)
        val normalizedUrl = urlResult.getOrElse { return@withContext Result.failure(it) }
        val cleanKey = rawApiKey.trim()
        if (cleanKey.length < 12) {
            return@withContext Result.failure(IllegalArgumentException("Enter the full secret key generated in your Admin WebUI."))
        }

        _status.value = SyncUiStatus.Syncing
        try {
            val service = HearthsteadSyncClient.createService(normalizedUrl)
            val response = service.whoAmI(HearthsteadSyncClient.bearerHeader(cleanKey))
            if (response.code() == 401) {
                val msg = "Invalid or revoked secret key. Rotate or check your key in the LAN Admin WebUI."
                _status.value = SyncUiStatus.AuthError(msg)
                return@withContext Result.failure(IllegalStateException(msg))
            }
            if (response.code() == 429) {
                val msg = "Temporarily locked out after repeated bad attempts. Please wait a few minutes."
                _status.value = SyncUiStatus.AuthError(msg)
                return@withContext Result.failure(IllegalStateException(msg))
            }
            val body = response.body()
            if (!response.isSuccessful || body == null) {
                val msg = "Server returned HTTP ${response.code()}."
                _status.value = SyncUiStatus.OfflinePending(countPendingChanges(), msg)
                return@withContext Result.failure(IllegalStateException(msg))
            }

            val role = runCatching { PartnerRole.valueOf(body.authenticatedUser.role) }
                .getOrDefault(PartnerRole.PARTNER_1)

            preferencesStore.saveServerConnection(
                serverUrl = normalizedUrl,
                userApiKey = cleanKey,
                authenticatedRole = role,
                authenticatedUsername = body.authenticatedUser.username
            )

            val syncResult = syncNow(forceMasterReplace = true)
            if (syncResult.isSuccess) {
                Result.success("Connected as ${body.authenticatedUser.username} (${role.label}). Loaded master household catalog.")
            } else {
                // Connection saved even if server is in maintenance mode; local data remains intact until first master pull succeeds.
                Result.success("Connected as ${body.authenticatedUser.username}. ${syncResult.exceptionOrNull()?.message ?: ""}")
            }
        } catch (e: Exception) {
            val msg = "Could not reach server (${e.localizedMessage ?: "network unavailable"})."
            _status.value = SyncUiStatus.OfflinePending(countPendingChanges(), msg)
            Result.failure(IllegalStateException(msg))
        }
    }

    suspend fun disconnectServer() = withContext(Dispatchers.IO) {
        preferencesStore.disconnectServer()
        _status.value = SyncUiStatus.LocalOnly
    }

    /**
     * Lightweight foreground polling: checks GET /api/v1/sync/version first so any admin
     * Full Catalog Reset (catalogEpoch increment) triggers an atomic master pull BEFORE any
     * stale local rows are pushed.
     */
    suspend fun checkVersionAndSyncIfNeeded() = withContext(Dispatchers.IO) {
        val prefs = preferencesStore.getPreferencesOnce()
        if (!prefs.isServerConnected) {
            _status.value = SyncUiStatus.LocalOnly
            return@withContext
        }
        val dirtyCount = countPendingChanges()
        try {
            val service = HearthsteadSyncClient.createService(prefs.serverUrl)
            val res = service.getSyncVersion(HearthsteadSyncClient.bearerHeader(prefs.userApiKey))
            when {
                res.code() == 503 -> {
                    _status.value = SyncUiStatus.MaintenanceOffline(
                        pendingCount = dirtyCount,
                        message = "Server in Maintenance Mode — working offline"
                    )
                }
                res.code() == 401 -> {
                    _status.value = SyncUiStatus.AuthError("Key revoked or invalid — reconnect in Server Sync")
                }
                res.isSuccessful -> {
                    val versionBody = res.body()
                    val remoteRev = versionBody?.serverRevision ?: prefs.lastSyncedRevision
                    val remoteEpoch = versionBody?.catalogEpoch ?: prefs.lastSyncedCatalogEpoch
                    when {
                        prefs.lastSyncedCatalogEpoch == 0L || remoteEpoch > prefs.lastSyncedCatalogEpoch -> {
                            syncNow(forceMasterReplace = true)
                        }
                        dirtyCount > 0 || remoteRev > prefs.lastSyncedRevision -> {
                            syncNow(forceMasterReplace = false)
                        }
                        _status.value !is SyncUiStatus.Synced -> {
                            _status.value = SyncUiStatus.Synced(prefs.lastSyncedAtMs, remoteRev)
                        }
                    }
                }
            }
        } catch (_: Exception) {
            _status.value = SyncUiStatus.OfflinePending(
                pendingCount = dirtyCount,
                message = "Offline — changes saved on device"
            )
        }
    }

    /**
     * Full atomic push + pull delta sync against POST /api/v1/sync, or a pull-only atomic
     * master catalog replacement on first link / admin Full Catalog Reset.
     */
    suspend fun syncNow(forceMasterReplace: Boolean = false): Result<Unit> = syncMutex.withLock {
        withContext(Dispatchers.IO) {
            val prefs = preferencesStore.getPreferencesOnce()
            if (!prefs.isServerConnected) {
                _status.value = SyncUiStatus.LocalOnly
                return@withContext Result.success(Unit)
            }

            _status.value = SyncUiStatus.Syncing
            try {
                val service = HearthsteadSyncClient.createService(prefs.serverUrl)
                val bearer = HearthsteadSyncClient.bearerHeader(prefs.userApiKey)
                var replaceMaster = forceMasterReplace || prefs.lastSyncedCatalogEpoch == 0L

                // Guard against pushing stale pre-reset rows if an admin ran Full Catalog Reset.
                if (!replaceMaster && countPendingChanges() > 0) {
                    val versionRes = service.getSyncVersion(bearer)
                    when {
                        versionRes.code() == 503 -> {
                            val pending = countPendingChanges()
                            val msg = "Server in Maintenance Mode — $pending change(s) queued offline"
                            _status.value = SyncUiStatus.MaintenanceOffline(pending, msg)
                            return@withContext Result.failure(IllegalStateException(msg))
                        }
                        versionRes.code() == 401 -> {
                            val msg = "Secret key revoked or invalid. Reconnect in Server Sync."
                            _status.value = SyncUiStatus.AuthError(msg)
                            return@withContext Result.failure(IllegalStateException(msg))
                        }
                        versionRes.isSuccessful -> {
                            val remoteEpoch = versionRes.body()?.catalogEpoch ?: prefs.lastSyncedCatalogEpoch
                            if (remoteEpoch > prefs.lastSyncedCatalogEpoch) {
                                replaceMaster = true
                            }
                        }
                    }
                }

                if (replaceMaster) {
                    val response = service.syncBatch(
                        bearerAuth = bearer,
                        request = SyncRequest(
                            lastSyncedRevision = 0L,
                            push = SyncPushPayload()
                        )
                    )
                    val handledError = handleSyncErrorCode(response.code(), response.isSuccessful && response.body() != null)
                    if (handledError != null) return@withContext handledError

                    val body = response.body()!!
                    replaceLocalFromServer(body.pull)
                    preferencesStore.markAllLocalPacksApplied()

                    val authRole = runCatching { PartnerRole.valueOf(body.authenticatedUser.role) }
                        .getOrDefault(prefs.effectiveRole)

                    preferencesStore.applyRemoteHouseholdDirectory(
                        authenticatedUsername = body.authenticatedUser.username,
                        authenticatedRole = authRole,
                        partner1Name = body.household.partner1Name,
                        partner2Name = body.household.partner2Name,
                        childName = body.household.childName,
                        toddlerName = body.household.toddlerName,
                        weeklyStarGoal = body.household.weeklyStarGoal,
                        weeklyRewardTitle = body.household.weeklyRewardTitle,
                        youngChildHelperEnabled = body.household.youngChildHelperEnabled,
                        remoteSettingsUpdatedAtMs = body.household.updatedAtMs,
                        serverRevision = body.serverRevision,
                        catalogEpoch = body.catalogEpoch
                    )

                    val nowMs = System.currentTimeMillis()
                    _status.value = SyncUiStatus.Synced(nowMs, body.serverRevision)
                    return@withContext Result.success(Unit)
                }

                val allSystems = systemDao.getAllSystemsIncludingDeleted()
                val systemIdToSyncId = allSystems.associate { it.id to it.syncId }
                val allTasks = taskDao.getAllTasksOnce()
                val taskIdToSyncId = allTasks.associate { it.id to it.syncId }

                val dirtySystems = systemDao.getDirtySystems()
                val dirtyTasks = taskDao.getDirtyTasks()
                val dirtyLogs = logDao.getDirtyLogs()
                val dirtyToddler = toddlerDao.getDirtyToddlerChores()
                val dirtyEvents = completionDao.getDirtyEvents()
                val dirtySupplies = supplyDao.getDirtySupplies()

                val pushPayload = SyncPushPayload(
                    systems = dirtySystems.map {
                        RemoteHomeSystem(
                            syncId = it.syncId,
                            name = it.name,
                            category = it.category,
                            condition = it.condition.name,
                            installEra = it.installEra,
                            modelOrSpec = it.modelOrSpec,
                            filterOrSupplyNote = it.filterOrSupplyNote,
                            safetyOrWatchNote = it.safetyOrWatchNote,
                            iconKey = it.iconKey,
                            houseFloor = it.houseFloor.name,
                            updatedAtMs = it.updatedAtMs,
                            deletedAtMs = it.deletedAtMs
                        )
                    },
                    tasks = dirtyTasks.map {
                        RemoteHouseholdTask(
                            syncId = it.syncId,
                            title = it.title,
                            description = it.description,
                            category = it.category.name,
                            season = it.season?.name,
                            systemSyncId = it.systemId?.let { sid -> systemIdToSyncId[sid] },
                            assignee = it.assignee.name,
                            effortPoints = it.effortPoints,
                            cadenceDays = it.cadenceDays,
                            nextDueEpochDay = it.nextDueEpochDay,
                            lastCompletedEpochDay = it.lastCompletedEpochDay,
                            auroraTip = it.auroraTip,
                            isSeasonalDoneThisCycle = it.isSeasonalDoneThisCycle,
                            isQuietAfterBedtime = it.isQuietAfterBedtime,
                            alternatesPartners = it.alternatesPartners,
                            isTemporary = it.isTemporary,
                            houseFloor = it.houseFloor.name,
                            isSurvivalEssential = it.isSurvivalEssential,
                            microSteps = it.microSteps,
                            handoffFrom = it.handoffFrom?.name,
                            handoffTo = it.handoffTo?.name,
                            handoffNote = it.handoffNote,
                            handoffAtMs = it.handoffAtMs,
                            updatedAtMs = it.updatedAtMs,
                            deletedAtMs = it.deletedAtMs
                        )
                    },
                    serviceLogs = dirtyLogs.mapNotNull { log ->
                        val sysSyncId = systemIdToSyncId[log.systemId] ?: return@mapNotNull null
                        RemoteServiceLog(
                            syncId = log.syncId,
                            systemSyncId = sysSyncId,
                            performedEpochDay = log.performedEpochDay,
                            performedBy = log.performedBy.name,
                            summary = log.summary,
                            costCents = log.costCents,
                            notes = log.notes,
                            vendorName = log.vendorName,
                            receiptPhotoBase64 = log.receiptPhotoBase64,
                            updatedAtMs = log.updatedAtMs,
                            deletedAtMs = log.deletedAtMs
                        )
                    },
                    toddlerChores = dirtyToddler.map {
                        RemoteToddlerChore(
                            syncId = it.syncId,
                            title = it.title,
                            encouragement = it.encouragement,
                            iconKey = it.iconKey,
                            starsEarnedThisWeek = it.starsEarnedThisWeek,
                            completedToday = it.completedToday,
                            updatedAtMs = it.updatedAtMs,
                            deletedAtMs = it.deletedAtMs
                        )
                    },
                    completionEvents = dirtyEvents.map { ev ->
                        val linkedLogSyncId = ev.linkedServiceLogId?.let { logId ->
                            logDao.getLogById(logId)?.syncId
                        }
                        RemoteCompletionEvent(
                            syncId = ev.syncId,
                            taskSyncId = taskIdToSyncId[ev.taskId] ?: taskDao.getTaskById(ev.taskId)?.syncId ?: "",
                            taskTitle = ev.taskTitle,
                            completedBy = ev.completedBy.name,
                            effortPoints = ev.effortPoints,
                            completedEpochDay = ev.completedEpochDay,
                            previousDueEpochDay = ev.previousDueEpochDay,
                            previousLastCompletedEpochDay = ev.previousLastCompletedEpochDay,
                            previousSeasonalDone = ev.previousSeasonalDone,
                            previousAssignee = ev.previousAssignee.name,
                            linkedServiceLogSyncId = linkedLogSyncId,
                            updatedAtMs = ev.updatedAtMs,
                            deletedAtMs = ev.deletedAtMs
                        )
                    },
                    supplyItems = dirtySupplies.map { item ->
                        RemoteSupplyItem(
                            syncId = item.syncId,
                            name = item.name,
                            category = item.category.name,
                            specOrSize = item.specOrSize,
                            quantityNote = item.quantityNote,
                            systemSyncId = item.systemId?.let { sid -> systemIdToSyncId[sid] },
                            needsRestock = item.needsRestock,
                            markedLowBy = item.markedLowBy?.name,
                            updatedAtMs = item.updatedAtMs,
                            deletedAtMs = item.deletedAtMs
                        )
                    },
                    settings = if (prefs.effectiveRole != PartnerRole.CHILD && prefs.settingsUpdatedAtMs > 0L) {
                        RemoteSettingsPatch(
                            toddlerName = prefs.toddlerName,
                            weeklyStarGoal = prefs.weeklyStarGoal,
                            weeklyRewardTitle = prefs.weeklyRewardTitle,
                            youngChildHelperEnabled = prefs.youngChildHelperEnabled,
                            updatedAtMs = prefs.settingsUpdatedAtMs
                        )
                    } else null
                )

                val response = service.syncBatch(
                    bearerAuth = bearer,
                    request = SyncRequest(
                        lastSyncedRevision = prefs.lastSyncedRevision,
                        push = pushPayload
                    )
                )

                val handledError = handleSyncErrorCode(response.code(), response.isSuccessful && response.body() != null)
                if (handledError != null) return@withContext handledError

                val body = response.body()!!

                // If the server's catalogEpoch advanced concurrently, immediately perform a full
                // pull-only replacement so this device cleanly adopts the reset master catalog.
                if (body.catalogEpoch > prefs.lastSyncedCatalogEpoch) {
                    val freshResponse = service.syncBatch(
                        bearerAuth = bearer,
                        request = SyncRequest(
                            lastSyncedRevision = 0L,
                            push = SyncPushPayload()
                        )
                    )
                    val freshError = handleSyncErrorCode(freshResponse.code(), freshResponse.isSuccessful && freshResponse.body() != null)
                    if (freshError != null) return@withContext freshError

                    val freshBody = freshResponse.body()!!
                    replaceLocalFromServer(freshBody.pull)
                    preferencesStore.markAllLocalPacksApplied()
                    val authRole = runCatching { PartnerRole.valueOf(freshBody.authenticatedUser.role) }
                        .getOrDefault(prefs.effectiveRole)
                    preferencesStore.applyRemoteHouseholdDirectory(
                        authenticatedUsername = freshBody.authenticatedUser.username,
                        authenticatedRole = authRole,
                        partner1Name = freshBody.household.partner1Name,
                        partner2Name = freshBody.household.partner2Name,
                        childName = freshBody.household.childName,
                        toddlerName = freshBody.household.toddlerName,
                        weeklyStarGoal = freshBody.household.weeklyStarGoal,
                        weeklyRewardTitle = freshBody.household.weeklyRewardTitle,
                        youngChildHelperEnabled = freshBody.household.youngChildHelperEnabled,
                        remoteSettingsUpdatedAtMs = freshBody.household.updatedAtMs,
                        serverRevision = freshBody.serverRevision,
                        catalogEpoch = freshBody.catalogEpoch
                    )
                    val nowMs = System.currentTimeMillis()
                    _status.value = SyncUiStatus.Synced(nowMs, freshBody.serverRevision)
                    return@withContext Result.success(Unit)
                }

                // Clear dirty flags for pushed items
                if (dirtySystems.isNotEmpty()) systemDao.clearDirtyBySyncIds(dirtySystems.map { it.syncId })
                if (dirtyTasks.isNotEmpty()) taskDao.clearDirtyBySyncIds(dirtyTasks.map { it.syncId })
                if (dirtyLogs.isNotEmpty()) logDao.clearDirtyBySyncIds(dirtyLogs.map { it.syncId })
                if (dirtyToddler.isNotEmpty()) toddlerDao.clearDirtyBySyncIds(dirtyToddler.map { it.syncId })
                if (dirtyEvents.isNotEmpty()) completionDao.clearDirtyBySyncIds(dirtyEvents.map { it.syncId })
                if (dirtySupplies.isNotEmpty()) supplyDao.clearDirtyBySyncIds(dirtySupplies.map { it.syncId })

                // Merge pulled deltas from server into Room
                mergePullPayload(body.pull)

                val authRole = runCatching { PartnerRole.valueOf(body.authenticatedUser.role) }
                    .getOrDefault(prefs.effectiveRole)

                preferencesStore.applyRemoteHouseholdDirectory(
                    authenticatedUsername = body.authenticatedUser.username,
                    authenticatedRole = authRole,
                    partner1Name = body.household.partner1Name,
                    partner2Name = body.household.partner2Name,
                    childName = body.household.childName,
                    toddlerName = body.household.toddlerName,
                    weeklyStarGoal = body.household.weeklyStarGoal,
                    weeklyRewardTitle = body.household.weeklyRewardTitle,
                    youngChildHelperEnabled = body.household.youngChildHelperEnabled,
                    remoteSettingsUpdatedAtMs = body.household.updatedAtMs,
                    serverRevision = body.serverRevision,
                    catalogEpoch = body.catalogEpoch
                )

                val nowMs = System.currentTimeMillis()
                _status.value = SyncUiStatus.Synced(nowMs, body.serverRevision)
                Result.success(Unit)
            } catch (e: Exception) {
                val pending = countPendingChanges()
                val msg = if (pending > 0) {
                    "Offline — $pending pending edit(s) saved safely"
                } else {
                    "Offline — using cached household ledger"
                }
                _status.value = SyncUiStatus.OfflinePending(pending, msg)
                Result.failure(e)
            }
        }
    }

    private suspend fun handleSyncErrorCode(code: Int, isValidBody: Boolean): Result<Unit>? {
        return when {
            code == 503 -> {
                val pending = countPendingChanges()
                val msg = "Server in Maintenance Mode — $pending change(s) queued offline"
                _status.value = SyncUiStatus.MaintenanceOffline(pending, msg)
                Result.failure(IllegalStateException(msg))
            }
            code == 401 -> {
                val msg = "Secret key revoked or invalid. Reconnect in Server Sync."
                _status.value = SyncUiStatus.AuthError(msg)
                Result.failure(IllegalStateException(msg))
            }
            code == 429 -> {
                val msg = "Rate limited by server. Will retry shortly."
                _status.value = SyncUiStatus.OfflinePending(countPendingChanges(), msg)
                Result.failure(IllegalStateException(msg))
            }
            !isValidBody -> {
                val msg = "Sync failed (HTTP $code). Working offline."
                _status.value = SyncUiStatus.OfflinePending(countPendingChanges(), msg)
                Result.failure(IllegalStateException(msg))
            }
            else -> null
        }
    }

    /**
     * Atomically replaces all six local Room catalog tables with the authoritative snapshot
     * pulled from the self-hosted server (used on first link and after an admin Full Catalog Reset).
     */
    internal suspend fun replaceLocalFromServer(pull: SyncPullPayload) {
        val activePull = SyncPullPayload(
            systems = pull.systems.filter { it.deletedAtMs == null },
            tasks = pull.tasks.filter { it.deletedAtMs == null },
            serviceLogs = pull.serviceLogs.filter { it.deletedAtMs == null },
            toddlerChores = pull.toddlerChores.filter { it.deletedAtMs == null },
            completionEvents = pull.completionEvents.filter { it.deletedAtMs == null },
            supplyItems = pull.supplyItems.filter { it.deletedAtMs == null }
        )
        database.withTransaction {
            completionDao.clearAll()
            logDao.clearAll()
            supplyDao.clearAll()
            toddlerDao.clearAll()
            taskDao.clearAll()
            systemDao.clearAll()
            mergePullPayload(activePull)
        }
    }

    /**
     * Merges remote delta rows into local Room database using Last-Write-Wins (updatedAtMs)
     * and resolves cross-device syncIds to local Room primary key IDs.
     */
    internal suspend fun mergePullPayload(pull: SyncPullPayload) {
        // 1. Merge Systems first so foreign keys exist for tasks & logs
        for (remote in pull.systems) {
            val existing = systemDao.getSystemBySyncId(remote.syncId)
            val parsedFloor = runCatching { HouseFloor.valueOf(remote.houseFloor) }.getOrDefault(HouseFloor.WHOLE_HOME)
            if (existing == null) {
                systemDao.insertSystem(
                    HomeSystemEntity(
                        name = remote.name,
                        category = remote.category,
                        condition = runCatching { SystemCondition.valueOf(remote.condition) }.getOrDefault(SystemCondition.REFRESHED),
                        installEra = remote.installEra,
                        modelOrSpec = remote.modelOrSpec,
                        filterOrSupplyNote = remote.filterOrSupplyNote,
                        safetyOrWatchNote = remote.safetyOrWatchNote,
                        iconKey = remote.iconKey,
                        houseFloor = parsedFloor,
                        syncId = remote.syncId,
                        updatedAtMs = remote.updatedAtMs,
                        deletedAtMs = remote.deletedAtMs,
                        needsSync = false
                    )
                )
            } else if (remote.updatedAtMs > existing.updatedAtMs) {
                systemDao.updateSystem(
                    existing.copy(
                        name = remote.name,
                        category = remote.category,
                        condition = runCatching { SystemCondition.valueOf(remote.condition) }.getOrDefault(existing.condition),
                        installEra = remote.installEra,
                        modelOrSpec = remote.modelOrSpec,
                        filterOrSupplyNote = remote.filterOrSupplyNote,
                        safetyOrWatchNote = remote.safetyOrWatchNote,
                        iconKey = remote.iconKey,
                        houseFloor = parsedFloor,
                        updatedAtMs = remote.updatedAtMs,
                        deletedAtMs = remote.deletedAtMs,
                        needsSync = false
                    )
                )
            }
        }

        val syncIdToLocalSystemId = systemDao.getAllSystemsIncludingDeleted().associate { it.syncId to it.id }

        // 2. Merge Household Tasks
        for (remote in pull.tasks) {
            val resolvedSystemId = remote.systemSyncId?.let { syncIdToLocalSystemId[it] }
            val existing = taskDao.getTaskBySyncId(remote.syncId)
            val parsedCategory = runCatching { TaskCategory.valueOf(remote.category) }.getOrDefault(TaskCategory.WEEKLY_CHORE)
            val parsedSeason = remote.season?.let { runCatching { ColoradoSeason.valueOf(it) }.getOrNull() }
            val parsedAssignee = runCatching { PartnerRole.valueOf(remote.assignee) }.getOrDefault(PartnerRole.UNASSIGNED)
            val parsedFloor = runCatching { HouseFloor.valueOf(remote.houseFloor) }.getOrDefault(HouseFloor.WHOLE_HOME)
            val parsedHandoffFrom = remote.handoffFrom?.let { runCatching { PartnerRole.valueOf(it) }.getOrNull() }
            val parsedHandoffTo = remote.handoffTo?.let { runCatching { PartnerRole.valueOf(it) }.getOrNull() }

            if (existing == null) {
                taskDao.insertTask(
                    HouseholdTaskEntity(
                        title = remote.title,
                        description = remote.description,
                        category = parsedCategory,
                        season = parsedSeason,
                        systemId = resolvedSystemId,
                        assignee = parsedAssignee,
                        effortPoints = remote.effortPoints.coerceIn(1, 3),
                        cadenceDays = remote.cadenceDays.coerceAtLeast(1),
                        nextDueEpochDay = remote.nextDueEpochDay,
                        lastCompletedEpochDay = remote.lastCompletedEpochDay,
                        auroraTip = remote.auroraTip,
                        isSeasonalDoneThisCycle = remote.isSeasonalDoneThisCycle,
                        isQuietAfterBedtime = remote.isQuietAfterBedtime,
                        alternatesPartners = remote.alternatesPartners,
                        isTemporary = remote.isTemporary,
                        houseFloor = parsedFloor,
                        isSurvivalEssential = remote.isSurvivalEssential,
                        microSteps = remote.microSteps,
                        handoffFrom = parsedHandoffFrom,
                        handoffTo = parsedHandoffTo,
                        handoffNote = remote.handoffNote,
                        handoffAtMs = remote.handoffAtMs,
                        syncId = remote.syncId,
                        updatedAtMs = remote.updatedAtMs,
                        deletedAtMs = remote.deletedAtMs,
                        needsSync = false
                    )
                )
            } else if (remote.updatedAtMs > existing.updatedAtMs) {
                taskDao.updateTask(
                    existing.copy(
                        title = remote.title,
                        description = remote.description,
                        category = parsedCategory,
                        season = parsedSeason,
                        systemId = resolvedSystemId,
                        assignee = parsedAssignee,
                        effortPoints = remote.effortPoints.coerceIn(1, 3),
                        cadenceDays = remote.cadenceDays.coerceAtLeast(1),
                        nextDueEpochDay = remote.nextDueEpochDay,
                        lastCompletedEpochDay = remote.lastCompletedEpochDay,
                        auroraTip = remote.auroraTip,
                        isSeasonalDoneThisCycle = remote.isSeasonalDoneThisCycle,
                        isQuietAfterBedtime = remote.isQuietAfterBedtime,
                        alternatesPartners = remote.alternatesPartners,
                        isTemporary = remote.isTemporary,
                        houseFloor = parsedFloor,
                        isSurvivalEssential = remote.isSurvivalEssential,
                        microSteps = remote.microSteps,
                        handoffFrom = parsedHandoffFrom,
                        handoffTo = parsedHandoffTo,
                        handoffNote = remote.handoffNote,
                        handoffAtMs = remote.handoffAtMs,
                        updatedAtMs = remote.updatedAtMs,
                        deletedAtMs = remote.deletedAtMs,
                        needsSync = false
                    )
                )
            }
        }

        // 3. Merge Service Logs
        for (remote in pull.serviceLogs) {
            val resolvedSystemId = syncIdToLocalSystemId[remote.systemSyncId] ?: continue
            val existing = logDao.getLogBySyncId(remote.syncId)
            val parsedBy = runCatching { PartnerRole.valueOf(remote.performedBy) }.getOrDefault(PartnerRole.PARTNER_1)
            if (existing == null) {
                logDao.insertLog(
                    ServiceLogEntity(
                        systemId = resolvedSystemId,
                        performedEpochDay = remote.performedEpochDay,
                        performedBy = parsedBy,
                        summary = remote.summary,
                        costCents = remote.costCents.coerceAtLeast(0),
                        notes = remote.notes,
                        vendorName = remote.vendorName,
                        receiptPhotoBase64 = remote.receiptPhotoBase64,
                        syncId = remote.syncId,
                        updatedAtMs = remote.updatedAtMs,
                        deletedAtMs = remote.deletedAtMs,
                        needsSync = false
                    )
                )
            } else if (remote.updatedAtMs > existing.updatedAtMs) {
                logDao.updateLog(
                    existing.copy(
                        systemId = resolvedSystemId,
                        performedEpochDay = remote.performedEpochDay,
                        performedBy = parsedBy,
                        summary = remote.summary,
                        costCents = remote.costCents.coerceAtLeast(0),
                        notes = remote.notes,
                        vendorName = remote.vendorName,
                        receiptPhotoBase64 = remote.receiptPhotoBase64,
                        updatedAtMs = remote.updatedAtMs,
                        deletedAtMs = remote.deletedAtMs,
                        needsSync = false
                    )
                )
            }
        }

        // 4. Merge Toddler Chores
        for (remote in pull.toddlerChores) {
            val existing = toddlerDao.getBySyncId(remote.syncId)
            if (existing == null) {
                toddlerDao.insertToddlerChore(
                    ToddlerChoreEntity(
                        title = remote.title,
                        encouragement = remote.encouragement,
                        iconKey = remote.iconKey,
                        starsEarnedThisWeek = remote.starsEarnedThisWeek.coerceAtLeast(0),
                        completedToday = remote.completedToday,
                        syncId = remote.syncId,
                        updatedAtMs = remote.updatedAtMs,
                        deletedAtMs = remote.deletedAtMs,
                        needsSync = false
                    )
                )
            } else if (remote.updatedAtMs > existing.updatedAtMs) {
                toddlerDao.updateToddlerChore(
                    existing.copy(
                        title = remote.title,
                        encouragement = remote.encouragement,
                        iconKey = remote.iconKey,
                        starsEarnedThisWeek = remote.starsEarnedThisWeek.coerceAtLeast(0),
                        completedToday = remote.completedToday,
                        updatedAtMs = remote.updatedAtMs,
                        deletedAtMs = remote.deletedAtMs,
                        needsSync = false
                    )
                )
            }
        }

        // 5. Merge Completion Events
        for (remote in pull.completionEvents) {
            val existing = completionDao.getEventBySyncId(remote.syncId)
            val resolvedTaskId = taskDao.getTaskBySyncId(remote.taskSyncId)?.id ?: existing?.taskId ?: 0L
            val resolvedLogId = remote.linkedServiceLogSyncId?.let { logDao.getLogBySyncId(it)?.id }
            val completedBy = runCatching { PartnerRole.valueOf(remote.completedBy) }.getOrDefault(PartnerRole.PARTNER_1)
            val prevAssignee = runCatching { PartnerRole.valueOf(remote.previousAssignee) }.getOrDefault(PartnerRole.UNASSIGNED)

            if (existing == null) {
                completionDao.insertEvent(
                    TaskCompletionEventEntity(
                        taskId = resolvedTaskId,
                        taskTitle = remote.taskTitle,
                        completedBy = completedBy,
                        effortPoints = remote.effortPoints.coerceIn(1, 3),
                        completedEpochDay = remote.completedEpochDay,
                        previousDueEpochDay = remote.previousDueEpochDay,
                        previousLastCompletedEpochDay = remote.previousLastCompletedEpochDay,
                        previousSeasonalDone = remote.previousSeasonalDone,
                        previousAssignee = prevAssignee,
                        linkedServiceLogId = resolvedLogId,
                        syncId = remote.syncId,
                        updatedAtMs = remote.updatedAtMs,
                        deletedAtMs = remote.deletedAtMs,
                        needsSync = false
                    )
                )
            } else if (remote.updatedAtMs > existing.updatedAtMs) {
                completionDao.updateEvent(
                    existing.copy(
                        deletedAtMs = remote.deletedAtMs,
                        updatedAtMs = remote.updatedAtMs,
                        needsSync = false
                    )
                )
            }
        }

        // 6. Merge Supply Items
        for (remote in pull.supplyItems) {
            val existing = supplyDao.getBySyncId(remote.syncId)
            val resolvedSystemId = remote.systemSyncId?.let { syncIdToLocalSystemId[it] }
            val parsedCategory = runCatching { SupplyCategory.valueOf(remote.category) }.getOrDefault(SupplyCategory.OTHER)
            val parsedMarkedBy = remote.markedLowBy?.let { runCatching { PartnerRole.valueOf(it) }.getOrNull() }
            if (existing == null) {
                supplyDao.insertSupply(
                    SupplyItemEntity(
                        name = remote.name,
                        category = parsedCategory,
                        specOrSize = remote.specOrSize,
                        quantityNote = remote.quantityNote,
                        systemId = resolvedSystemId,
                        needsRestock = remote.needsRestock,
                        markedLowBy = parsedMarkedBy,
                        syncId = remote.syncId,
                        updatedAtMs = remote.updatedAtMs,
                        deletedAtMs = remote.deletedAtMs,
                        needsSync = false
                    )
                )
            } else if (remote.updatedAtMs > existing.updatedAtMs) {
                supplyDao.updateSupply(
                    existing.copy(
                        name = remote.name,
                        category = parsedCategory,
                        specOrSize = remote.specOrSize,
                        quantityNote = remote.quantityNote,
                        systemId = resolvedSystemId,
                        needsRestock = remote.needsRestock,
                        markedLowBy = parsedMarkedBy,
                        updatedAtMs = remote.updatedAtMs,
                        deletedAtMs = remote.deletedAtMs,
                        needsSync = false
                    )
                )
            }
        }
    }
}
