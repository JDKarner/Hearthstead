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
import com.example.data.model.SystemCondition
import com.example.data.model.TaskCategory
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
    val allTasks: List<HouseholdTaskEntity> = emptyList(),
    val todayTasks: List<HouseholdTaskEntity> = emptyList(),
    val overdueCount: Int = 0,
    val systems: List<HomeSystemEntity> = emptyList(),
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
    val serviceLogs: List<ServiceLogEntity> = emptyList()
)

class HomeLedgerViewModel(
    private val repository: HomeLedgerRepository,
    private val eveningQuietProvider: () -> Boolean = { DateUtils.isEveningQuietHours() }
) : ViewModel() {

    private val todayEpochDay = DateUtils.todayEpochDay()
    private val _selectedFilter = MutableStateFlow(TaskFilter.ALL)
    private val _selectedFloor = MutableStateFlow<HouseFloor?>(null)
    private val _selectedSeason = MutableStateFlow(DateUtils.currentColoradoSeason())
    private val _isEveningQuietHours = MutableStateFlow(eveningQuietProvider())
    private val _eveningQuietBypassed = MutableStateFlow(false)
    private val _undoPrompt = MutableStateFlow<UndoPrompt?>(null)
    val undoPrompt: StateFlow<UndoPrompt?> = _undoPrompt.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    private val _serverConnectFeedback = MutableStateFlow<String?>(null)
    val serverConnectFeedback: StateFlow<String?> = _serverConnectFeedback.asStateFlow()

    private var syncDebounceJob: Job? = null

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            repository.syncNow()
        }
    }

    private data class CoreDataBundle(
        val preferences: HouseholdPreferences,
        val tasks: List<HouseholdTaskEntity>,
        val systems: List<HomeSystemEntity>,
        val toddlerChores: List<ToddlerChoreEntity>,
        val recentCompletions: List<com.example.data.model.TaskCompletionEventEntity>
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

    private data class SyncMetaBundle(
        val filterMeta: FilterMetaBundle,
        val syncStatus: SyncUiStatus,
        val isRefreshing: Boolean
    )

    private val syncMetaFlow = combine(
        filterMetaFlow,
        repository.syncStatusFlow,
        _isRefreshing
    ) { filterMeta, status, refreshing ->
        SyncMetaBundle(filterMeta, status, refreshing)
    }

    val uiState: StateFlow<HearthsteadUiState> = combine(
        coreDataFlow,
        syncMetaFlow
    ) { bundle, meta ->
        val prefs = bundle.preferences
        val activeRole = prefs.effectiveRole
        val currentSeason = DateUtils.currentColoradoSeason()
        val fMeta = meta.filterMeta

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

        // After 7:00 PM, hide loud tasks and Top Floor tasks unless the parent taps "Show All"
        val isQuietSafeForEvening: (HouseholdTaskEntity) -> Boolean = { task ->
            task.isQuietAfterBedtime && task.houseFloor != HouseFloor.TOP_FLOOR
        }
        val hiddenByEveningQuiet = if (fMeta.isEveningQuietHours) {
            floorFiltered.count { !isQuietSafeForEvening(it) }
        } else {
            0
        }
        val finalTodayTasks = if (fMeta.isEveningQuietHours && !fMeta.eveningQuietBypassed) {
            floorFiltered.filter(isQuietSafeForEvening)
        } else {
            floorFiltered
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
            allTasks = bundle.tasks,
            todayTasks = finalTodayTasks,
            overdueCount = overdue,
            systems = bundle.systems,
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
        syncDebounceJob?.cancel()
        syncDebounceJob = viewModelScope.launch {
            delay(350)
            repository.syncNow()
        }
    }

    fun onAppResumed() {
        _isEveningQuietHours.value = eveningQuietProvider()
        viewModelScope.launch {
            repository.syncNow()
        }
    }

    fun pollServerVersion() {
        _isEveningQuietHours.value = eveningQuietProvider()
        viewModelScope.launch {
            repository.checkVersionAndSyncIfNeeded()
        }
    }

    fun refreshFromServer() {
        viewModelScope.launch {
            _isRefreshing.value = true
            try {
                repository.syncNow()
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
            repository.observeLogsForSystem(systemId)
        ) { system, tasks, logs ->
            SystemDetailUiState(
                system = system,
                linkedTasks = tasks,
                serviceLogs = logs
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
        houseFloor: HouseFloor = HouseFloor.WHOLE_HOME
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
                todayEpochDay = todayEpochDay
            )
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
        notes: String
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

    class Factory(private val repository: HomeLedgerRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(HomeLedgerViewModel::class.java)) {
                return HomeLedgerViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
