package com.example.data.repository

import com.example.data.local.AuroraHomeSeeder
import com.example.data.local.HearthsteadDatabase
import com.example.data.local.HouseholdPreferencesStore
import com.example.data.model.ColoradoSeason
import com.example.data.model.HomeSystemEntity
import com.example.data.model.HouseFloor
import com.example.data.model.HouseholdPreferences
import com.example.data.model.HouseholdTaskEntity
import com.example.data.model.PartnerRole
import com.example.data.model.ServiceLogEntity
import com.example.data.model.SupplyCategory
import com.example.data.model.SupplyItemEntity
import com.example.data.model.SystemCondition
import com.example.data.model.TaskCategory
import com.example.data.model.TaskCompletionEventEntity
import com.example.data.model.ThemeMode
import com.example.data.model.ToddlerChoreEntity
import com.example.util.DateUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class CompletionOutcome(
    val eventId: Long,
    val nextAssignee: PartnerRole,
    val didAlternate: Boolean,
    val wasTemporaryArchived: Boolean = false
)

class HomeLedgerRepository(
    private val database: HearthsteadDatabase,
    private val preferencesStore: HouseholdPreferencesStore
) {
    private val taskDao = database.householdTaskDao()
    private val systemDao = database.homeSystemDao()
    private val logDao = database.serviceLogDao()
    private val toddlerDao = database.toddlerChoreDao()
    private val completionDao = database.taskCompletionDao()
    private val supplyDao = database.supplyItemDao()
    private val seedMutex = Mutex()
    val syncEngine = SyncEngine(database, preferencesStore)

    val preferencesFlow: Flow<HouseholdPreferences> = preferencesStore.preferencesFlow
    val allTasksFlow: Flow<List<HouseholdTaskEntity>> = taskDao.observeAllTasks()
    val allSystemsFlow: Flow<List<HomeSystemEntity>> = systemDao.observeAllSystems()
    val allToddlerChoresFlow: Flow<List<ToddlerChoreEntity>> = toddlerDao.observeAllToddlerChores()
    val allSuppliesFlow: Flow<List<SupplyItemEntity>> = supplyDao.observeAllSupplies()
    val syncStatusFlow: StateFlow<SyncUiStatus> = syncEngine.status

    fun observeWeeklyCompletions(todayEpochDay: Long = DateUtils.todayEpochDay()): Flow<List<TaskCompletionEventEntity>> =
        completionDao.observeRecentCompletions(todayEpochDay - 6L)

    fun observeCompletionHistory(sinceEpochDay: Long): Flow<List<TaskCompletionEventEntity>> =
        completionDao.observeRecentCompletions(sinceEpochDay)

    fun observeRecentLogsSince(sinceEpochDay: Long): Flow<List<ServiceLogEntity>> =
        logDao.observeLogsSince(sinceEpochDay)

    fun observeSystemById(systemId: Long): Flow<HomeSystemEntity?> = systemDao.observeSystemById(systemId)

    fun observeLogsForSystem(systemId: Long): Flow<List<ServiceLogEntity>> = logDao.observeLogsForSystem(systemId)

    fun observeTasksForSystem(systemId: Long): Flow<List<HouseholdTaskEntity>> = taskDao.observeTasksForSystem(systemId)

    fun observeSuppliesForSystem(systemId: Long): Flow<List<SupplyItemEntity>> =
        supplyDao.observeSuppliesForSystem(systemId)

    suspend fun ensureSeeded() = seedMutex.withLock {
        if (preferencesStore.getPreferencesOnce().isServerConnected) {
            return@withLock
        }
        AuroraHomeSeeder.seedIfEmpty(database)
        if (!preferencesStore.isMissionViejoPackApplied()) {
            AuroraHomeSeeder.applyMissionViejoPackIfNeeded(database)
            preferencesStore.markMissionViejoPackApplied()
        }
        if (!preferencesStore.isQuietPartner2PackApplied()) {
            AuroraHomeSeeder.applyQuietPartner2PackIfNeeded(database)
            preferencesStore.markQuietPartner2PackApplied()
        }
        if (!preferencesStore.isJoshuaCadyPackApplied()) {
            AuroraHomeSeeder.applyJoshuaCadyRoutineIfNeeded(database)
            preferencesStore.markJoshuaCadyPackApplied()
        }
        if (!preferencesStore.isChoreDivisionPackApplied()) {
            AuroraHomeSeeder.applyJoshuaCadyChoreDivisionIfNeeded(database)
            preferencesStore.markChoreDivisionPackApplied()
        }
        if (!preferencesStore.isExpandedCatalogPackApplied()) {
            AuroraHomeSeeder.applyExpandedCatalogPackIfNeeded(database)
            preferencesStore.markExpandedCatalogPackApplied()
        }
        if (!preferencesStore.isHouseLayoutPackApplied()) {
            AuroraHomeSeeder.applyHouseLayoutPackIfNeeded(database)
            preferencesStore.markHouseLayoutPackApplied()
        }
        if (!preferencesStore.isAdhdHouseholdPackApplied()) {
            AuroraHomeSeeder.applyAdhdHouseholdPackIfNeeded(database)
            preferencesStore.markAdhdHouseholdPackApplied()
        }
        if (!preferencesStore.isSuppliesPackApplied()) {
            AuroraHomeSeeder.applySuppliesPackIfNeeded(database)
            preferencesStore.markSuppliesPackApplied()
        }
    }

    suspend fun verifyAndConnectServer(serverUrl: String, apiKey: String): Result<String> =
        syncEngine.verifyAndConnect(serverUrl, apiKey)

    suspend fun disconnectServer() = syncEngine.disconnectServer()

    suspend fun syncNow(): Result<Unit> = syncEngine.syncNow()

    suspend fun checkVersionAndSyncIfNeeded() = syncEngine.checkVersionAndSyncIfNeeded()

    suspend fun setActivePartner(partner: PartnerRole) {
        preferencesStore.setActivePartner(partner)
    }

    suspend fun updateHouseholdSettings(
        partner1Name: String,
        partner2Name: String,
        childName: String,
        toddlerName: String,
        weeklyStarGoal: Int,
        weeklyRewardTitle: String,
        youngChildHelperEnabled: Boolean,
        themeMode: ThemeMode
    ) {
        preferencesStore.updateHouseholdSettings(
            partner1Name = partner1Name,
            partner2Name = partner2Name,
            childName = childName,
            toddlerName = toddlerName,
            weeklyStarGoal = weeklyStarGoal,
            weeklyRewardTitle = weeklyRewardTitle,
            youngChildHelperEnabled = youngChildHelperEnabled,
            themeMode = themeMode
        )
    }

    suspend fun updateReminderSettings(
        remindersEnabled: Boolean,
        morningNudgeEnabled: Boolean,
        eveningLaunchpadNudgeEnabled: Boolean,
        safetyAlertNudgeEnabled: Boolean
    ) {
        preferencesStore.updateReminderSettings(
            remindersEnabled = remindersEnabled,
            morningNudgeEnabled = morningNudgeEnabled,
            eveningLaunchpadNudgeEnabled = eveningLaunchpadNudgeEnabled,
            safetyAlertNudgeEnabled = safetyAlertNudgeEnabled
        )
    }

    /**
     * Completes a task, rolls forward its recurring nextDueEpochDay, flips partner assignment if
     * [HouseholdTaskEntity.alternatesPartners] is enabled, logs a ServiceLogEntry if linked to a
     * HomeSystem, and marks all touched records dirty for immediate sync.
     */
    suspend fun completeTask(
        taskId: Long,
        completedBy: PartnerRole,
        optionalNote: String = "",
        todayEpochDay: Long = DateUtils.todayEpochDay()
    ): CompletionOutcome? {
        val task = taskDao.getTaskById(taskId) ?: return null
        val actor = if (completedBy == PartnerRole.UNASSIGNED) PartnerRole.PARTNER_1 else completedBy
        val nextDue = todayEpochDay + task.cadenceDays.coerceAtLeast(1)
        val nowMs = System.currentTimeMillis()

        var serviceLogId: Long? = null
        if (task.systemId != null) {
            serviceLogId = logDao.insertLog(
                ServiceLogEntity(
                    systemId = task.systemId,
                    performedEpochDay = todayEpochDay,
                    performedBy = actor,
                    summary = task.title,
                    costCents = 0,
                    notes = optionalNote.ifBlank { "Completed routine maintenance." },
                    updatedAtMs = nowMs,
                    needsSync = true
                )
            )
        }

        val nextAssignee = if (task.alternatesPartners) {
            if (actor == PartnerRole.PARTNER_1) PartnerRole.PARTNER_2 else PartnerRole.PARTNER_1
        } else {
            // Preserve Open (UNASSIGNED) chores so either partner can continue picking them up,
            // while TaskCompletionEventEntity still credits `actor` for Weekly Balance points.
            task.assignee
        }

        val updatedTask = if (task.isTemporary) {
            // One-off temporary tasks archive upon completion (instead of rescheduling),
            // while logging points to Weekly Balance and remaining restorable via Undo.
            task.copy(
                lastCompletedEpochDay = todayEpochDay,
                handoffFrom = null,
                handoffTo = null,
                handoffNote = "",
                handoffAtMs = null,
                deletedAtMs = nowMs,
                updatedAtMs = nowMs,
                needsSync = true
            )
        } else {
            task.copy(
                assignee = nextAssignee,
                nextDueEpochDay = nextDue,
                lastCompletedEpochDay = todayEpochDay,
                isSeasonalDoneThisCycle = if (task.season != null) true else task.isSeasonalDoneThisCycle,
                handoffFrom = null,
                handoffTo = null,
                handoffNote = "",
                handoffAtMs = null,
                updatedAtMs = nowMs,
                needsSync = true
            )
        }
        taskDao.updateTask(updatedTask)

        val eventId = completionDao.insertEvent(
            TaskCompletionEventEntity(
                taskId = task.id,
                taskTitle = task.title,
                completedBy = actor,
                effortPoints = task.effortPoints,
                completedEpochDay = todayEpochDay,
                previousDueEpochDay = task.nextDueEpochDay,
                previousLastCompletedEpochDay = task.lastCompletedEpochDay,
                previousSeasonalDone = task.isSeasonalDoneThisCycle,
                previousAssignee = task.assignee,
                linkedServiceLogId = serviceLogId,
                updatedAtMs = nowMs,
                needsSync = true
            )
        )

        return CompletionOutcome(
            eventId = eventId,
            nextAssignee = nextAssignee,
            didAlternate = !task.isTemporary && task.alternatesPartners,
            wasTemporaryArchived = task.isTemporary
        )
    }

    suspend fun undoCompletion(eventId: Long) {
        val event = completionDao.getEventById(eventId) ?: return
        val nowMs = System.currentTimeMillis()
        val task = taskDao.getTaskById(event.taskId)
        if (task != null) {
            taskDao.updateTask(
                task.copy(
                    assignee = event.previousAssignee,
                    nextDueEpochDay = event.previousDueEpochDay,
                    lastCompletedEpochDay = event.previousLastCompletedEpochDay,
                    isSeasonalDoneThisCycle = event.previousSeasonalDone,
                    deletedAtMs = null,
                    updatedAtMs = nowMs,
                    needsSync = true
                )
            )
        }
        event.linkedServiceLogId?.let { logDao.softDeleteLogById(it, nowMs) }
        completionDao.softDeleteEventById(eventId, nowMs)
    }

    suspend fun reassignTask(taskId: Long, newAssignee: PartnerRole) {
        taskDao.updateAssignee(taskId, newAssignee, System.currentTimeMillis())
    }

    suspend fun handOffTask(
        taskId: Long,
        fromRole: PartnerRole,
        toRole: PartnerRole,
        note: String
    ) {
        val task = taskDao.getTaskById(taskId) ?: return
        val sender = if (fromRole == PartnerRole.PARTNER_1 || fromRole == PartnerRole.PARTNER_2) {
            fromRole
        } else {
            PartnerRole.PARTNER_1
        }
        val recipient = if (toRole == PartnerRole.PARTNER_1 || toRole == PartnerRole.PARTNER_2) {
            toRole
        } else if (sender == PartnerRole.PARTNER_1) {
            PartnerRole.PARTNER_2
        } else {
            PartnerRole.PARTNER_1
        }
        val nowMs = System.currentTimeMillis()
        taskDao.updateTask(
            task.copy(
                assignee = recipient,
                handoffFrom = sender,
                handoffTo = recipient,
                handoffNote = note.trim().take(160),
                handoffAtMs = nowMs,
                updatedAtMs = nowMs,
                needsSync = true
            )
        )
    }

    suspend fun acknowledgeHandoff(taskId: Long) {
        val task = taskDao.getTaskById(taskId) ?: return
        val nowMs = System.currentTimeMillis()
        taskDao.updateTask(
            task.copy(
                handoffFrom = null,
                handoffTo = null,
                handoffNote = "",
                handoffAtMs = null,
                updatedAtMs = nowMs,
                needsSync = true
            )
        )
    }

    suspend fun snoozeTaskToTomorrow(
        taskId: Long,
        todayEpochDay: Long = DateUtils.todayEpochDay()
    ) {
        val task = taskDao.getTaskById(taskId) ?: return
        taskDao.updateTask(
            task.copy(
                nextDueEpochDay = todayEpochDay + 1L,
                updatedAtMs = System.currentTimeMillis(),
                needsSync = true
            )
        )
    }

    suspend fun snoozeTasksToTomorrow(
        taskIds: List<Long>,
        todayEpochDay: Long = DateUtils.todayEpochDay()
    ): Int {
        val nowMs = System.currentTimeMillis()
        var count = 0
        for (id in taskIds) {
            val task = taskDao.getTaskById(id) ?: continue
            taskDao.updateTask(
                task.copy(
                    nextDueEpochDay = todayEpochDay + 1L,
                    updatedAtMs = nowMs,
                    needsSync = true
                )
            )
            count++
        }
        return count
    }

    suspend fun addTask(
        title: String,
        description: String,
        category: TaskCategory,
        season: ColoradoSeason?,
        systemId: Long?,
        assignee: PartnerRole,
        effortPoints: Int,
        cadenceDays: Int,
        auroraTip: String = "",
        isQuietAfterBedtime: Boolean = false,
        alternatesPartners: Boolean = false,
        isTemporary: Boolean = false,
        houseFloor: HouseFloor = HouseFloor.WHOLE_HOME,
        isSurvivalEssential: Boolean = false,
        microSteps: String = "",
        todayEpochDay: Long = DateUtils.todayEpochDay()
    ): Long {
        val cleanedMicroSteps = microSteps.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString("\n")
        return taskDao.insertTask(
            HouseholdTaskEntity(
                title = title.trim(),
                description = description.trim(),
                category = category,
                season = season,
                systemId = systemId,
                assignee = assignee,
                effortPoints = effortPoints.coerceIn(1, 3),
                cadenceDays = cadenceDays.coerceAtLeast(1),
                nextDueEpochDay = todayEpochDay,
                auroraTip = auroraTip.trim(),
                isQuietAfterBedtime = isQuietAfterBedtime,
                alternatesPartners = if (isTemporary) false else alternatesPartners,
                isTemporary = isTemporary,
                houseFloor = houseFloor,
                isSurvivalEssential = isSurvivalEssential,
                microSteps = cleanedMicroSteps,
                updatedAtMs = System.currentTimeMillis(),
                needsSync = true
            )
        )
    }

    suspend fun updateTask(
        task: HouseholdTaskEntity,
        title: String,
        description: String,
        category: TaskCategory,
        season: ColoradoSeason?,
        systemId: Long?,
        assignee: PartnerRole,
        effortPoints: Int,
        cadenceDays: Int,
        auroraTip: String,
        isQuietAfterBedtime: Boolean,
        alternatesPartners: Boolean,
        houseFloor: HouseFloor,
        isSurvivalEssential: Boolean,
        microSteps: String
    ) {
        val current = taskDao.getTaskById(task.id) ?: task
        val cleanedMicroSteps = microSteps.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .joinToString("\n")
        val resolvedSeason = if (category == TaskCategory.SEASONAL_AURORA) {
            season ?: current.season ?: ColoradoSeason.SPRING
        } else {
            null
        }
        val nowMs = maxOf(System.currentTimeMillis(), current.updatedAtMs + 1L)
        taskDao.updateTask(
            current.copy(
                title = title.trim(),
                description = description.trim(),
                category = category,
                season = resolvedSeason,
                systemId = systemId,
                assignee = assignee,
                effortPoints = effortPoints.coerceIn(1, 3),
                cadenceDays = cadenceDays.coerceAtLeast(1),
                auroraTip = auroraTip.trim(),
                isQuietAfterBedtime = isQuietAfterBedtime,
                alternatesPartners = if (current.isTemporary) false else alternatesPartners,
                houseFloor = houseFloor,
                isSurvivalEssential = isSurvivalEssential,
                microSteps = cleanedMicroSteps,
                updatedAtMs = nowMs,
                needsSync = true
            )
        )
    }

    suspend fun deleteTask(taskId: Long) {
        taskDao.softDeleteTaskById(taskId, System.currentTimeMillis())
    }

    suspend fun resetSeasonChecklist(season: ColoradoSeason, tasks: List<HouseholdTaskEntity>) {
        val nowMs = System.currentTimeMillis()
        tasks.filter { it.season == season && it.isSeasonalDoneThisCycle }.forEach { task ->
            taskDao.updateTask(
                task.copy(
                    isSeasonalDoneThisCycle = false,
                    updatedAtMs = nowMs,
                    needsSync = true
                )
            )
        }
    }

    suspend fun addSystem(
        name: String,
        category: String,
        condition: SystemCondition,
        installEra: String,
        modelOrSpec: String,
        filterOrSupplyNote: String,
        safetyOrWatchNote: String,
        iconKey: String = "appliance",
        houseFloor: HouseFloor = HouseFloor.WHOLE_HOME
    ): Long {
        return systemDao.insertSystem(
            HomeSystemEntity(
                name = name.trim(),
                category = category.trim().ifBlank { "Home System" },
                condition = condition,
                installEra = installEra.trim().ifBlank { "Updated" },
                modelOrSpec = modelOrSpec.trim(),
                filterOrSupplyNote = filterOrSupplyNote.trim(),
                safetyOrWatchNote = safetyOrWatchNote.trim(),
                iconKey = iconKey,
                houseFloor = houseFloor,
                updatedAtMs = System.currentTimeMillis(),
                needsSync = true
            )
        )
    }

    suspend fun updateSystem(system: HomeSystemEntity) {
        systemDao.updateSystem(
            system.copy(
                updatedAtMs = System.currentTimeMillis(),
                needsSync = true
            )
        )
    }

    suspend fun addServiceLog(
        systemId: Long,
        performedBy: PartnerRole,
        summary: String,
        costCents: Int,
        notes: String,
        vendorName: String = "",
        receiptPhotoBase64: String = "",
        performedEpochDay: Long = DateUtils.todayEpochDay()
    ): Long {
        val actor = if (performedBy == PartnerRole.UNASSIGNED) PartnerRole.PARTNER_1 else performedBy
        return logDao.insertLog(
            ServiceLogEntity(
                systemId = systemId,
                performedEpochDay = performedEpochDay,
                performedBy = actor,
                summary = summary.trim(),
                costCents = costCents.coerceAtLeast(0),
                notes = notes.trim(),
                vendorName = vendorName.trim(),
                receiptPhotoBase64 = receiptPhotoBase64.trim(),
                updatedAtMs = System.currentTimeMillis(),
                needsSync = true
            )
        )
    }

    suspend fun deleteServiceLog(logId: Long) {
        logDao.softDeleteLogById(logId, System.currentTimeMillis())
    }

    suspend fun addSupplyItem(
        name: String,
        category: SupplyCategory,
        specOrSize: String = "",
        quantityNote: String = "",
        systemId: Long? = null,
        needsRestock: Boolean = true,
        markedLowBy: PartnerRole? = null
    ): Long {
        return supplyDao.insertSupply(
            SupplyItemEntity(
                name = name.trim(),
                category = category,
                specOrSize = specOrSize.trim(),
                quantityNote = quantityNote.trim(),
                systemId = systemId,
                needsRestock = needsRestock,
                markedLowBy = if (needsRestock) markedLowBy else null,
                updatedAtMs = System.currentTimeMillis(),
                needsSync = true
            )
        )
    }

    suspend fun toggleSupplyRestock(supplyId: Long, actorRole: PartnerRole) {
        val existing = supplyDao.getById(supplyId) ?: return
        val nowLow = !existing.needsRestock
        supplyDao.updateSupply(
            existing.copy(
                needsRestock = nowLow,
                markedLowBy = if (nowLow) actorRole else null,
                updatedAtMs = System.currentTimeMillis(),
                needsSync = true
            )
        )
    }

    suspend fun deleteSupplyItem(supplyId: Long) {
        supplyDao.softDeleteById(supplyId, System.currentTimeMillis())
    }

    suspend fun toggleToddlerChore(choreId: Long) {
        val existing = toddlerDao.getById(choreId) ?: return
        val nowCompleted = !existing.completedToday
        val nextStars = if (nowCompleted) {
            existing.starsEarnedThisWeek + 1
        } else {
            (existing.starsEarnedThisWeek - 1).coerceAtLeast(0)
        }
        toddlerDao.updateToddlerChore(
            existing.copy(
                completedToday = nowCompleted,
                starsEarnedThisWeek = nextStars,
                updatedAtMs = System.currentTimeMillis(),
                needsSync = true
            )
        )
    }

    suspend fun addToddlerChore(title: String, encouragement: String, iconKey: String) {
        toddlerDao.insertToddlerChore(
            ToddlerChoreEntity(
                title = title.trim(),
                encouragement = encouragement.trim().ifBlank { "Great job, little helper!" },
                iconKey = iconKey,
                updatedAtMs = System.currentTimeMillis(),
                needsSync = true
            )
        )
    }

    suspend fun deleteToddlerChore(choreId: Long) {
        toddlerDao.softDeleteById(choreId, System.currentTimeMillis())
    }

    suspend fun resetToddlerToday() {
        toddlerDao.resetTodayFlags(System.currentTimeMillis())
    }

    suspend fun resetToddlerWeek() {
        toddlerDao.resetWeeklyStars(System.currentTimeMillis())
    }
}
