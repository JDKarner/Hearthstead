package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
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
import com.example.data.repository.HomeLedgerRepository
import com.example.data.repository.SyncUiStatus
import com.example.util.DateUtils
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class TaskFilter(val label: String) {
    ALL("All"),
    MINE("Mine"),
    QUIET("Quiet"),
    UNASSIGNED("Open"),
    OVERDUE("Overdue")
}

data class UndoPrompt(
    val eventId: Long,
    val message: String
)

data class HearthsteadUiState(
    val isLoading: Boolean = true,
    val preferences: HouseholdPreferences = HouseholdPreferences(),
    val todayEpochDay: Long = DateUtils.todayEpochDay(),
    val selectedFilter: TaskFilter = TaskFilter.ALL,
    val selectedFloor: HouseFloor? = null,
    val selectedSeason: ColoradoSeason = DateUtils.currentColoradoSeason(),
    val isEveningQuietHours: Boolean = false,
    val eveningQuietBypassed: Boolean = false,
    val hiddenByEveningQuietCount: Int = 0,
    val focusModeEnabled: Boolean = false,
    val lowBatteryModeEnabled: Boolean = false,
    val spotlightTask: HouseholdTaskEntity? = null,
    val totalMatchingBeforeFocusCount: Int = 0,
    val allTasks: List<HouseholdTaskEntity> = emptyList(),
    val todayTasks: List<HouseholdTaskEntity> = emptyList(),
    val overdueCount: Int = 0,
    val systems: List<HomeSystemEntity> = emptyList(),
    val supplies: List<SupplyItemEntity> = emptyList(),
    val lowStockCount: Int = 0,
    val historyCompletions: List<TaskCompletionEventEntity> = emptyList(),
    val historyServiceLogs: List<ServiceLogEntity> = emptyList(),
    val toddlerChores: List<ToddlerChoreEntity> = emptyList(),
    val weeklyBalance: WeeklyWorkloadBalance = WeeklyWorkloadBalance(
        partner1CompletedPts = 0,
        partner2CompletedPts = 0,
        partner1AssignedUpcomingPts = 0,
        partner2AssignedUpcomingPts = 0,
        unassignedUpcomingPts = 0,
        partner1Share = 0.5f,
        statusHeadline = "Loading home ledger…",
        coachingHint = "",
        isBalanced = true
    ),
    val totalToddlerStarsThisWeek: Int = 0,
    val syncStatus: SyncUiStatus = SyncUiStatus.LocalOnly,
    val isRefreshing: Boolean = false
)

data class SystemDetailUiState(
    val system: HomeSystemEntity? = null,
    val linkedTasks: List<HouseholdTaskEntity> = emptyList(),
    val linkedSupplies: List<SupplyItemEntity> = emptyList(),
    val serviceLogs: List<ServiceLogEntity> = emptyList(),
    val totalSpendCents: Int = 0
)

class HomeLedgerViewModel(
    private val repository: HomeLedgerRepository,
    private val eveningQuietProvider: () -> Boolean = { DateUtils.isEveningQuietHours() },
    private val onWidgetDataChanged: () -> Unit = {}
) : ViewModel() {

    private val todayEpochDay = DateUtils.todayEpochDay()
    private val _selectedFilter = MutableStateFlow(TaskFilter.ALL)
    private val _selectedFloor = MutableStateFlow<HouseFloor?>(null)
    private val _selectedSeason = MutableStateFlow(DateUtils.currentColoradoSeason())
    private val _isEveningQuietHours = MutableStateFlow(eveningQuietProvider())
    private val _eveningQuietBypassed = MutableStateFlow(false)
    private val _focusModeEnabled = MutableStateFlow(false)
    private val _lowBatteryModeEnabled = MutableStateFlow(false)
    private val _spotlightTaskId = MutableStateFlow<Long?>(null)
    private val _undoPrompt = MutableStateFlow<UndoPrompt?>(null)
    val undoPrompt: StateFlow<UndoPrompt?> = _undoPrompt.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    private val _serverConnectFeedback = MutableStateFlow<String?>(null)
    val serverConnectFeedback: StateFlow<String?> = _serverConnectFeedback.asStateFlow()

    private var syncDebounceJob: Job? = null

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            onWidgetDataChanged()
            repository.syncNow()
            onWidgetDataChanged()
        }
    }

    private data class CoreDataBundle(
        val preferences: HouseholdPreferences,
        val tasks: List<HouseholdTaskEntity>,
        val systems: List<HomeSystemEntity>,
        val toddlerChores: List<ToddlerChoreEntity>,
        val recentCompletions: List<TaskCompletionEventEntity>
    )

    private data class ExtraDataBundle(
        val supplies: List<SupplyItemEntity>,
        val historyCompletions: List<TaskCompletionEventEntity>,
        val historyServiceLogs: List<ServiceLogEntity>
    )

    private val coreDataFlow = combine(
        repository.preferencesFlow,
        repository.allTasksFlow,
        repository.allSystemsFlow,
        repository.allToddlerChoresFlow,
        repository.observeWeeklyCompletions(todayEpochDay)
    ) { prefs, tasks, systems, toddler, completions ->
        CoreDataBundle(prefs, tasks, systems, toddler, completions)
    }

    private val extraDataFlow = combine(
        repository.allSuppliesFlow,
        repository.observeCompletionHistory(todayEpochDay - 29L),
        repository.observeRecentLogsSince(todayEpochDay - 29L)
    ) { supplies, historyCompletions, historyLogs ->
        ExtraDataBundle(supplies, historyCompletions, historyLogs)
    }

    private data class FilterMetaBundle(
        val filter: TaskFilter,
        val floor: HouseFloor?,
        val season: ColoradoSeason,
        val isEveningQuietHours: Boolean,
        val eveningQuietBypassed: Boolean
    )

    private val filterMetaFlow = combine(
        _selectedFilter,
        _selectedFloor,
        _selectedSeason,
        _isEveningQuietHours,
        _eveningQuietBypassed
    ) { filter, floor, season, quietHours, bypassed ->
        FilterMetaBundle(filter, floor, season, quietHours, bypassed)
    }

    private data class AdhdModeBundle(
        val focusModeEnabled: Boolean,
        val lowBatteryModeEnabled: Boolean,
        val spotlightTaskId: Long?
    )

    private val adhdModeFlow = combine(
        _focusModeEnabled,
        _lowBatteryModeEnabled,
        _spotlightTaskId
    ) { focus, lowBattery, spotlightId ->
        AdhdModeBundle(focus, lowBattery, spotlightId)
    }

    private data class SyncMetaBundle(
        val filterMeta: FilterMetaBundle,
        val adhdMode: AdhdModeBundle,
        val syncStatus: SyncUiStatus,
        val isRefreshing: Boolean
    )

    private val syncMetaFlow = combine(
        filterMetaFlow,
        adhdModeFlow,
        repository.syncStatusFlow,
        _isRefreshing
    ) { filterMeta, adhdMode, status, refreshing ->
        SyncMetaBundle(filterMeta, adhdMode, status, refreshing)
    }

    val uiState: StateFlow<HearthsteadUiState> = combine(
        coreDataFlow,
        extraDataFlow,
        syncMetaFlow
    ) { bundle, extra, meta ->
        val prefs = bundle.preferences
        val activeRole = prefs.effectiveRole
        val currentSeason = DateUtils.currentColoradoSeason()
        val fMeta = meta.filterMeta
        val adhd = meta.adhdMode

        // Today dashboard shows everyday chores + system maintenance + overdue/current-season urgent items
        val dashboardCandidates = bundle.tasks.filter { task ->
            task.category != TaskCategory.SEASONAL_AURORA ||
                (task.season == currentSeason && !task.isSeasonalDoneThisCycle && task.nextDueEpochDay <= todayEpochDay + 7L)
        }

        val roleFiltered = when (fMeta.filter) {
            TaskFilter.ALL -> dashboardCandidates
            TaskFilter.MINE -> dashboardCandidates.filter { it.assignee == activeRole }
            TaskFilter.QUIET -> dashboardCandidates.filter {
                it.isQuietAfterBedtime && it.houseFloor != HouseFloor.TOP_FLOOR
            }
            TaskFilter.UNASSIGNED -> dashboardCandidates.filter { it.assignee == PartnerRole.UNASSIGNED }
            TaskFilter.OVERDUE -> dashboardCandidates.filter { it.nextDueEpochDay <= todayEpochDay }
        }

        val floorFiltered = if (fMeta.floor != null) {
            roleFiltered.filter { it.houseFloor == fMeta.floor }
        } else {
            roleFiltered
        }

        // Low-Battery Day mode trims the list down to bare-minimum survival essentials
        val lowBatteryFiltered = if (adhd.lowBatteryModeEnabled) {
            floorFiltered.filter { it.isSurvivalEssential }
        } else {
            floorFiltered
        }

        // After 7:00 PM, hide loud tasks and Top Floor tasks unless the parent taps "Show All"
        val isQuietSafeForEvening: (HouseholdTaskEntity) -> Boolean = { task ->
            task.isQuietAfterBedtime && task.houseFloor != HouseFloor.TOP_FLOOR
        }
        val hiddenByEveningQuiet = if (fMeta.isEveningQuietHours) {
            lowBatteryFiltered.count { !isQuietSafeForEvening(it) }
        } else {
            0
        }
        val eligibleTasks = if (fMeta.isEveningQuietHours && !fMeta.eveningQuietBypassed) {
            lowBatteryFiltered.filter(isQuietSafeForEvening)
        } else {
            lowBatteryFiltered
        }

        val resolvedSpotlight = if (adhd.focusModeEnabled && eligibleTasks.isNotEmpty()) {
            eligibleTasks.firstOrNull { it.id == adhd.spotlightTaskId }
                ?: eligibleTasks.firstOrNull { it.nextDueEpochDay <= todayEpochDay && it.effortPoints <= 2 }
                ?: eligibleTasks.first()
        } else {
            null
        }

        // Focus Mode shows the 1 spotlight task plus up to 2 ready quick-preview tasks (max 3 total)
        val finalTodayTasks = if (adhd.focusModeEnabled && resolvedSpotlight != null) {
            eligibleTasks.filter { it.id != resolvedSpotlight.id }.take(2)
        } else {
            eligibleTasks
        }

        val overdue = dashboardCandidates.count { it.nextDueEpochDay < todayEpochDay }

        val balance = WorkloadBalanceCalculator.calculate(
            completionsLast7Days = bundle.recentCompletions,
            allTasks = bundle.tasks,
            preferences = prefs,
            todayEpochDay = todayEpochDay
        )

        HearthsteadUiState(
            isLoading = false,
            preferences = prefs,
            todayEpochDay = todayEpochDay,
            selectedFilter = fMeta.filter,
            selectedFloor = fMeta.floor,
            selectedSeason = fMeta.season,
            isEveningQuietHours = fMeta.isEveningQuietHours,
            eveningQuietBypassed = fMeta.eveningQuietBypassed,
            hiddenByEveningQuietCount = hiddenByEveningQuiet,
            focusModeEnabled = adhd.focusModeEnabled,
            lowBatteryModeEnabled = adhd.lowBatteryModeEnabled,
            spotlightTask = resolvedSpotlight,
            totalMatchingBeforeFocusCount = eligibleTasks.size,
            allTasks = bundle.tasks,
            todayTasks = finalTodayTasks,
            overdueCount = overdue,
            systems = bundle.systems,
            supplies = extra.supplies,
            lowStockCount = extra.supplies.count { it.needsRestock },
            historyCompletions = extra.historyCompletions,
            historyServiceLogs = extra.historyServiceLogs,
            toddlerChores = bundle.toddlerChores,
            weeklyBalance = balance,
            totalToddlerStarsThisWeek = bundle.toddlerChores.sumOf { it.starsEarnedThisWeek },
            syncStatus = meta.syncStatus,
            isRefreshing = meta.isRefreshing
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = HearthsteadUiState()
    )

    private fun triggerDebouncedSync() {
        onWidgetDataChanged()
        syncDebounceJob?.cancel()
        syncDebounceJob = viewModelScope.launch {
            delay(350)
            repository.syncNow()
            onWidgetDataChanged()
        }
    }

    fun onAppResumed() {
        _isEveningQuietHours.value = eveningQuietProvider()
        viewModelScope.launch {
            repository.syncNow()
            onWidgetDataChanged()
        }
    }

    fun pollServerVersion() {
        _isEveningQuietHours.value = eveningQuietProvider()
        viewModelScope.launch {
            repository.checkVersionAndSyncIfNeeded()
            onWidgetDataChanged()
        }
    }

    fun refreshFromServer() {
        viewModelScope.launch {
            _isRefreshing.value = true
            try {
                repository.syncNow()
                onWidgetDataChanged()
            } finally {
                _isRefreshing.value = false
            }
        }
    }

    fun connectToServer(serverUrl: String, apiKey: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _serverConnectFeedback.value = null
            val result = repository.verifyAndConnectServer(serverUrl, apiKey)
            result.fold(
                onSuccess = { msg ->
                    _serverConnectFeedback.value = msg
                    onWidgetDataChanged()
                    onSuccess()
                },
                onFailure = { err ->
                    _serverConnectFeedback.value = err.message ?: "Connection failed"
                }
            )
        }
    }

    fun disconnectServer() {
        viewModelScope.launch {
            repository.disconnectServer()
            _serverConnectFeedback.value = "Disconnected. Using local-only device storage."
        }
    }

    fun clearServerConnectFeedback() {
        _serverConnectFeedback.value = null
    }

    fun observeSystemDetail(systemId: Long): Flow<SystemDetailUiState> {
        return combine(
            repository.observeSystemById(systemId),
            repository.observeTasksForSystem(systemId),
            repository.observeSuppliesForSystem(systemId),
            repository.observeLogsForSystem(systemId)
        ) { system, tasks, supplies, logs ->
            SystemDetailUiState(
                system = system,
                linkedTasks = tasks,
                linkedSupplies = supplies,
                serviceLogs = logs,
                totalSpendCents = logs.sumOf { it.costCents }
            )
        }
    }

    fun selectFilter(filter: TaskFilter) {
        _selectedFilter.value = filter
    }

    fun selectFloor(floor: HouseFloor?) {
        _selectedFloor.value = floor
    }

    fun toggleEveningQuietBypass() {
        _eveningQuietBypassed.value = !_eveningQuietBypassed.value
    }

    fun toggleFocusMode() {
        val enabling = !_focusModeEnabled.value
        _focusModeEnabled.value = enabling
        if (!enabling) {
            _spotlightTaskId.value = null
        }
    }

    fun toggleLowBatteryMode() {
        _lowBatteryModeEnabled.value = !_lowBatteryModeEnabled.value
    }

    fun pickRandomFocusTask() {
        val state = uiState.value
        val activeRole = state.preferences.effectiveRole
        val currentSeason = DateUtils.currentColoradoSeason()

        val candidates = state.allTasks.filter { task ->
            task.category != TaskCategory.SEASONAL_AURORA ||
                (task.season == currentSeason && !task.isSeasonalDoneThisCycle && task.nextDueEpochDay <= todayEpochDay + 7L)
        }.let { list ->
            when (state.selectedFilter) {
                TaskFilter.ALL -> list
                TaskFilter.MINE -> list.filter { it.assignee == activeRole }
                TaskFilter.QUIET -> list.filter { it.isQuietAfterBedtime && it.houseFloor != HouseFloor.TOP_FLOOR }
                TaskFilter.UNASSIGNED -> list.filter { it.assignee == PartnerRole.UNASSIGNED }
                TaskFilter.OVERDUE -> list.filter { it.nextDueEpochDay <= todayEpochDay }
            }
        }.let { list ->
            if (state.selectedFloor != null) list.filter { it.houseFloor == state.selectedFloor } else list
        }.let { list ->
            if (state.lowBatteryModeEnabled) list.filter { it.isSurvivalEssential } else list
        }.let { list ->
            if (state.isEveningQuietHours && !state.eveningQuietBypassed) {
                list.filter { it.isQuietAfterBedtime && it.houseFloor != HouseFloor.TOP_FLOOR }
            } else {
                list
            }
        }

        if (candidates.isEmpty()) return
        _focusModeEnabled.value = true

        val currentSpotlightId = state.spotlightTask?.id ?: _spotlightTaskId.value
        val nonRepeating = candidates.filter { it.id != currentSpotlightId }
        val pool = if (nonRepeating.isNotEmpty()) nonRepeating else candidates
        val quickWinPool = pool.filter { it.effortPoints <= 2 }
        val chosen = (if (quickWinPool.isNotEmpty()) quickWinPool else pool).random()
        _spotlightTaskId.value = chosen.id
    }

    fun snoozeTaskToTomorrow(task: HouseholdTaskEntity) {
        viewModelScope.launch {
            repository.snoozeTaskToTomorrow(task.id, todayEpochDay)
            if (_spotlightTaskId.value == task.id) {
                _spotlightTaskId.value = null
            }
            _statusMessage.value = "Pushed \"${task.title}\" to tomorrow"
            triggerDebouncedSync()
        }
    }

    fun snoozeAllOverdueToTomorrow() {
        val state = uiState.value
        val currentSeason = DateUtils.currentColoradoSeason()
        val overdueIds = state.allTasks.filter { task ->
            val onDashboard = task.category != TaskCategory.SEASONAL_AURORA ||
                (task.season == currentSeason && !task.isSeasonalDoneThisCycle && task.nextDueEpochDay <= todayEpochDay + 7L)
            onDashboard && task.nextDueEpochDay < todayEpochDay
        }.map { it.id }

        if (overdueIds.isEmpty()) return
        viewModelScope.launch {
            val count = repository.snoozeTasksToTomorrow(overdueIds, todayEpochDay)
            if (_spotlightTaskId.value in overdueIds) {
                _spotlightTaskId.value = null
            }
            _statusMessage.value = "Pushed $count overdue task${if (count == 1) "" else "s"} to tomorrow"
            triggerDebouncedSync()
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun selectSeason(season: ColoradoSeason) {
        _selectedSeason.value = season
    }

    fun switchActivePartner(partner: PartnerRole) {
        // When server-connected with a per-user secret key, identity is locked to that key's role
        if (uiState.value.preferences.isServerConnected) return
        viewModelScope.launch {
            repository.setActivePartner(partner)
        }
    }

    fun completeTask(task: HouseholdTaskEntity, note: String = "") {
        viewModelScope.launch {
            val actor = uiState.value.preferences.effectiveRole
            val outcome = repository.completeTask(
                taskId = task.id,
                completedBy = actor,
                optionalNote = note,
                todayEpochDay = todayEpochDay
            )
            if (outcome != null) {
                val actorName = uiState.value.preferences.displayNameFor(actor)
                val suffix = when {
                    outcome.wasTemporaryArchived -> " · One-off temp task archived"
                    outcome.didAlternate -> " · Next up: ${uiState.value.preferences.displayNameFor(outcome.nextAssignee)}"
                    else -> ""
                }
                _undoPrompt.value = UndoPrompt(
                    eventId = outcome.eventId,
                    message = "$actorName completed \"${task.title}\" (+${task.effortPoints} pt${if (task.effortPoints > 1) "s" else ""})$suffix"
                )
                triggerDebouncedSync()
            }
        }
    }

    fun undoLastCompletion(eventId: Long) {
        viewModelScope.launch {
            repository.undoCompletion(eventId)
            _undoPrompt.value = null
            triggerDebouncedSync()
        }
    }

    fun clearUndoPrompt() {
        _undoPrompt.value = null
    }

    fun cycleTaskAssignee(task: HouseholdTaskEntity) {
        val includeChildRole = !uiState.value.preferences.youngChildHelperEnabled ||
            uiState.value.preferences.effectiveRole == PartnerRole.CHILD
        val next = when (task.assignee) {
            PartnerRole.PARTNER_1 -> PartnerRole.PARTNER_2
            PartnerRole.PARTNER_2 -> if (includeChildRole) PartnerRole.CHILD else PartnerRole.UNASSIGNED
            PartnerRole.CHILD -> PartnerRole.UNASSIGNED
            PartnerRole.UNASSIGNED -> PartnerRole.PARTNER_1
        }
        viewModelScope.launch {
            repository.reassignTask(task.id, next)
            triggerDebouncedSync()
        }
    }

    fun assignTaskTo(taskId: Long, role: PartnerRole) {
        viewModelScope.launch {
            repository.reassignTask(taskId, role)
            triggerDebouncedSync()
        }
    }

    fun handOffTask(task: HouseholdTaskEntity, note: String) {
        viewModelScope.launch {
            val prefs = uiState.value.preferences
            val fromRole = prefs.effectiveRole
            val toRole = prefs.otherPartnerOf(fromRole)
            repository.handOffTask(
                taskId = task.id,
                fromRole = fromRole,
                toRole = toRole,
                note = note
            )
            _statusMessage.value = "Handed off \"${task.title}\" to ${prefs.displayNameFor(toRole)}"
            triggerDebouncedSync()
        }
    }

    fun acknowledgeHandoff(task: HouseholdTaskEntity) {
        viewModelScope.launch {
            repository.acknowledgeHandoff(task.id)
            _statusMessage.value = "Acknowledged handoff for \"${task.title}\""
            triggerDebouncedSync()
        }
    }

    fun addTask(
        title: String,
        description: String,
        category: TaskCategory,
        season: ColoradoSeason?,
        systemId: Long?,
        assignee: PartnerRole,
        effortPoints: Int,
        cadenceDays: Int,
        auroraTip: String,
        isQuietAfterBedtime: Boolean = false,
        alternatesPartners: Boolean = false,
        isTemporary: Boolean = false,
        houseFloor: HouseFloor = HouseFloor.WHOLE_HOME,
        isSurvivalEssential: Boolean = false,
        microSteps: String = ""
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.addTask(
                title = title,
                description = description,
                category = category,
                season = season,
                systemId = systemId,
                assignee = assignee,
                effortPoints = effortPoints,
                cadenceDays = cadenceDays,
                auroraTip = auroraTip,
                isQuietAfterBedtime = isQuietAfterBedtime,
                alternatesPartners = alternatesPartners,
                isTemporary = isTemporary,
                houseFloor = houseFloor,
                isSurvivalEssential = isSurvivalEssential,
                microSteps = microSteps,
                todayEpochDay = todayEpochDay
            )
            triggerDebouncedSync()
        }
    }

    fun updateTask(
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
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.updateTask(
                task = task,
                title = title,
                description = description,
                category = category,
                season = season,
                systemId = systemId,
                assignee = assignee,
                effortPoints = effortPoints,
                cadenceDays = cadenceDays,
                auroraTip = auroraTip,
                isQuietAfterBedtime = isQuietAfterBedtime,
                alternatesPartners = alternatesPartners,
                houseFloor = houseFloor,
                isSurvivalEssential = isSurvivalEssential,
                microSteps = microSteps
            )
            _statusMessage.value = "Updated \"${title.trim()}\""
            triggerDebouncedSync()
        }
    }

    fun deleteTask(taskId: Long) {
        viewModelScope.launch {
            repository.deleteTask(taskId)
            triggerDebouncedSync()
        }
    }

    fun resetSeasonChecklist(season: ColoradoSeason) {
        viewModelScope.launch {
            repository.resetSeasonChecklist(season, uiState.value.allTasks)
            triggerDebouncedSync()
        }
    }

    fun addSystem(
        name: String,
        category: String,
        condition: SystemCondition,
        installEra: String,
        modelOrSpec: String,
        filterOrSupplyNote: String,
        safetyOrWatchNote: String,
        houseFloor: HouseFloor = HouseFloor.WHOLE_HOME
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.addSystem(
                name = name,
                category = category,
                condition = condition,
                installEra = installEra,
                modelOrSpec = modelOrSpec,
                filterOrSupplyNote = filterOrSupplyNote,
                safetyOrWatchNote = safetyOrWatchNote,
                houseFloor = houseFloor
            )
            triggerDebouncedSync()
        }
    }

    fun updateSystem(system: HomeSystemEntity) {
        viewModelScope.launch {
            repository.updateSystem(system)
            triggerDebouncedSync()
        }
    }

    fun addServiceLog(
        systemId: Long,
        summary: String,
        costDollarsInput: String,
        notes: String,
        vendorName: String = "",
        receiptPhotoBase64: String = ""
    ) {
        if (summary.isBlank()) return
        val cents = costDollarsInput.trim()
            .replace("$", "")
            .replace(",", "")
            .toDoubleOrNull()
            ?.let { (it * 100.0).toInt().coerceAtLeast(0) }
            ?: 0
        viewModelScope.launch {
            repository.addServiceLog(
                systemId = systemId,
                performedBy = uiState.value.preferences.effectiveRole,
                summary = summary,
                costCents = cents,
                notes = notes,
                vendorName = vendorName,
                receiptPhotoBase64 = receiptPhotoBase64,
                performedEpochDay = todayEpochDay
            )
            triggerDebouncedSync()
        }
    }

    fun deleteServiceLog(logId: Long) {
        viewModelScope.launch {
            repository.deleteServiceLog(logId)
            triggerDebouncedSync()
        }
    }

    fun addSupplyItem(
        name: String,
        category: SupplyCategory,
        specOrSize: String = "",
        quantityNote: String = "",
        systemId: Long? = null,
        needsRestock: Boolean = true
    ) {
        if (name.isBlank()) return
        viewModelScope.launch {
            val actor = uiState.value.preferences.effectiveRole
            repository.addSupplyItem(
                name = name,
                category = category,
                specOrSize = specOrSize,
                quantityNote = quantityNote,
                systemId = systemId,
                needsRestock = needsRestock,
                markedLowBy = if (needsRestock) actor else null
            )
            _statusMessage.value = if (needsRestock) {
                "Added \"${name.trim()}\" to Need to Buy"
            } else {
                "Saved \"${name.trim()}\" to Supplies"
            }
            triggerDebouncedSync()
        }
    }

    fun toggleSupplyRestock(supply: SupplyItemEntity) {
        viewModelScope.launch {
            val actor = uiState.value.preferences.effectiveRole
            repository.toggleSupplyRestock(supply.id, actor)
            _statusMessage.value = if (supply.needsRestock) {
                "Marked \"${supply.name}\" restocked"
            } else {
                "Flagged \"${supply.name}\" running low"
            }
            triggerDebouncedSync()
        }
    }

    fun deleteSupplyItem(supplyId: Long) {
        viewModelScope.launch {
            repository.deleteSupplyItem(supplyId)
            triggerDebouncedSync()
        }
    }

    fun toggleToddlerChore(choreId: Long) {
        viewModelScope.launch {
            repository.toggleToddlerChore(choreId)
            triggerDebouncedSync()
        }
    }

    fun addToddlerChore(title: String, encouragement: String, iconKey: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.addToddlerChore(title, encouragement, iconKey)
            triggerDebouncedSync()
        }
    }

    fun deleteToddlerChore(choreId: Long) {
        viewModelScope.launch {
            repository.deleteToddlerChore(choreId)
            triggerDebouncedSync()
        }
    }

    fun resetToddlerToday() {
        viewModelScope.launch {
            repository.resetToddlerToday()
            triggerDebouncedSync()
        }
    }

    fun resetToddlerWeek() {
        viewModelScope.launch {
            repository.resetToddlerWeek()
            triggerDebouncedSync()
        }
    }

    fun updateHouseholdSettings(
        partner1Name: String,
        partner2Name: String,
        childName: String,
        toddlerName: String,
        weeklyStarGoal: Int,
        weeklyRewardTitle: String,
        youngChildHelperEnabled: Boolean,
        themeMode: ThemeMode
    ) {
        viewModelScope.launch {
            repository.updateHouseholdSettings(
                partner1Name = partner1Name,
                partner2Name = partner2Name,
                childName = childName,
                toddlerName = toddlerName,
                weeklyStarGoal = weeklyStarGoal,
                weeklyRewardTitle = weeklyRewardTitle,
                youngChildHelperEnabled = youngChildHelperEnabled,
                themeMode = themeMode
            )
            triggerDebouncedSync()
        }
    }

    fun updateReminderSettings(
        remindersEnabled: Boolean,
        morningNudgeEnabled: Boolean,
        eveningLaunchpadNudgeEnabled: Boolean,
        safetyAlertNudgeEnabled: Boolean
    ) {
        viewModelScope.launch {
            repository.updateReminderSettings(
                remindersEnabled = remindersEnabled,
                morningNudgeEnabled = morningNudgeEnabled,
                eveningLaunchpadNudgeEnabled = eveningLaunchpadNudgeEnabled,
                safetyAlertNudgeEnabled = safetyAlertNudgeEnabled
            )
        }
    }

    class Factory(
        private val repository: HomeLedgerRepository,
        private val onWidgetDataChanged: () -> Unit = {}
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(HomeLedgerViewModel::class.java)) {
                return HomeLedgerViewModel(
                    repository = repository,
                    onWidgetDataChanged = onWidgetDataChanged
                ) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
