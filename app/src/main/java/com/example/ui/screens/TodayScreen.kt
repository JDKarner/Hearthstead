package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FilterCenterFocus
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ColoradoSeason
import com.example.data.model.HouseFloor
import com.example.data.model.HouseholdTaskEntity
import com.example.data.model.PartnerRole
import com.example.data.model.TaskCategory
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import com.example.ui.components.AddTaskDialog
import com.example.ui.components.EditTaskDialog
import com.example.ui.components.EmptyCraftsmanCard
import com.example.ui.components.EveningQuietHoursBanner
import com.example.ui.components.FocusSpotlightCard
import com.example.ui.components.HandoffTaskDialog
import com.example.ui.components.LowBatteryBanner
import com.example.ui.components.PartnerSwitcherBar
import com.example.ui.components.SyncStatusBanner
import com.example.ui.components.TaskCard
import com.example.ui.components.WeeklyBalanceCard
import com.example.ui.viewmodel.HearthsteadUiState
import com.example.ui.viewmodel.TaskFilter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodayScreen(
    uiState: HearthsteadUiState,
    onSwitchPartner: (PartnerRole) -> Unit,
    onSelectFilter: (TaskFilter) -> Unit,
    onSelectFloor: (HouseFloor?) -> Unit,
    onToggleEveningQuietBypass: () -> Unit,
    onToggleFocusMode: () -> Unit,
    onToggleLowBatteryMode: () -> Unit,
    onPickForMe: () -> Unit,
    onSnoozeTaskToTomorrow: (HouseholdTaskEntity) -> Unit,
    onSnoozeAllOverdue: () -> Unit,
    onCompleteTask: (HouseholdTaskEntity) -> Unit,
    onCycleAssignee: (HouseholdTaskEntity) -> Unit,
    onDeleteTask: (Long) -> Unit,
    onAddTask: (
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
        isTemporary: Boolean,
        houseFloor: HouseFloor,
        isSurvivalEssential: Boolean,
        microSteps: String
    ) -> Unit,
    onRefresh: () -> Unit,
    onOpenSync: () -> Unit,
    onOpenSettings: () -> Unit,
    onHandOffTask: (HouseholdTaskEntity, String) -> Unit = { _, _ -> },
    onAcknowledgeHandoff: (HouseholdTaskEntity) -> Unit = {},
    onUpdateTask: (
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
    ) -> Unit = { _, _, _, _, _, _, _, _, _, _, _, _, _, _, _ -> },
    onOpenSupplies: () -> Unit = {},
    onOpenWeeklyWins: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<HouseholdTaskEntity?>(null) }
    var handoffTargetTask by remember { mutableStateOf<HouseholdTaskEntity?>(null) }
    val systemNameById = remember(uiState.systems) {
        uiState.systems.associate { it.id to it.name }
    }

    PullToRefreshBox(
        isRefreshing = uiState.isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier.fillMaxSize()
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("today_task_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Craftsman Hero Header Card with Partner Switcher overlay
            item(key = "hero_banner") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(206.dp)
                        .clip(MaterialTheme.shapes.extraLarge)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_craftsman_home_hero_1796583951672),
                        contentDescription = stringResource(R.string.cd_hero_banner),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0x881A1713),
                                        Color(0x331A1713),
                                        Color(0xCC1C1814)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        PartnerSwitcherBar(
                            preferences = uiState.preferences,
                            syncStatus = uiState.syncStatus,
                            onSelectPartner = onSwitchPartner,
                            onOpenSync = onOpenSync,
                            onOpenSettings = onOpenSettings
                        )

                        Column {
                            Text(
                                text = "MISSION VIEJO, AURORA · 1980s 4-LEVEL HOME",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFF3E2C3)
                            )
                            Text(
                                text = "Hearthstead",
                                style = MaterialTheme.typography.headlineLarge,
                                color = Color(0xFFFFFCF7)
                            )
                            Text(
                                text = "Acting as ${uiState.preferences.displayNameFor(uiState.preferences.effectiveRole)} · Tap any chore to check off or swap",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFEDE4D4)
                            )
                        }
                    }
                }
            }

            if (uiState.preferences.isServerConnected) {
                item(key = "sync_status_banner") {
                    SyncStatusBanner(
                        syncStatus = uiState.syncStatus,
                        isServerConnected = uiState.preferences.isServerConnected,
                        onOpenSync = onOpenSync
                    )
                }
            }

            // Weekly Workload Balance Card
            item(key = "balance_card") {
                WeeklyBalanceCard(
                    balance = uiState.weeklyBalance,
                    preferences = uiState.preferences,
                    onOpenWeeklyWins = onOpenWeeklyWins
                )
            }

            // Overdue alert banner with quick Push to Tomorrow relief button
            if (uiState.overdueCount > 0) {
                item(key = "overdue_banner") {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                        onClick = { onSelectFilter(TaskFilter.OVERDUE) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("overdue_alert_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.WarningAmber,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "${uiState.overdueCount} item${if (uiState.overdueCount > 1) "s" else ""} overdue — tap to review",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = onSnoozeAllOverdue,
                                modifier = Modifier.testTag("snooze_all_overdue_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Snooze,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Push to Tomorrow")
                            }
                        }
                    }
                }
            }

            // Executive Function Bar: Focus Mode + Low-Battery Day + Pick For Me
            item(key = "executive_function_bar") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    item(key = "focus_chip") {
                        FilterChip(
                            selected = uiState.focusModeEnabled,
                            onClick = onToggleFocusMode,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.FilterCenterFocus,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text("Focus Mode (1–3)") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.testTag("focus_mode_chip")
                        )
                    }
                    item(key = "low_battery_chip") {
                        FilterChip(
                            selected = uiState.lowBatteryModeEnabled,
                            onClick = onToggleLowBatteryMode,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.BatterySaver,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text("Low-Battery Day") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.tertiary,
                                selectedLabelColor = MaterialTheme.colorScheme.onTertiary,
                                selectedLeadingIconColor = MaterialTheme.colorScheme.onTertiary
                            ),
                            modifier = Modifier.testTag("low_battery_mode_chip")
                        )
                    }
                    item(key = "pick_for_me_quick_chip") {
                        FilterChip(
                            selected = false,
                            onClick = onPickForMe,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Shuffle,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text("Pick For Me") },
                            modifier = Modifier.testTag("quick_pick_for_me_chip")
                        )
                    }
                    item(key = "restock_quick_chip") {
                        FilterChip(
                            selected = uiState.lowStockCount > 0,
                            onClick = onOpenSupplies,
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.ShoppingCart,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = {
                                Text(
                                    if (uiState.lowStockCount > 0) "Restock (${uiState.lowStockCount})" else "Supplies"
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                selectedLeadingIconColor = MaterialTheme.colorScheme.onSecondaryContainer
                            ),
                            modifier = Modifier.testTag("today_open_restock_chip")
                        )
                    }
                }
            }

            if (uiState.lowBatteryModeEnabled) {
                item(key = "low_battery_banner") {
                    LowBatteryBanner(onDisable = onToggleLowBatteryMode)
                }
            }

            // After-7 PM Quiet Mode banner (protects sleeping little ones from loud/upstairs chores)
            if (uiState.isEveningQuietHours && (uiState.hiddenByEveningQuietCount > 0 || uiState.eveningQuietBypassed)) {
                item(key = "evening_quiet_banner") {
                    EveningQuietHoursBanner(
                        hiddenCount = uiState.hiddenByEveningQuietCount,
                        isBypassed = uiState.eveningQuietBypassed,
                        onToggleBypass = onToggleEveningQuietBypass
                    )
                }
            }

            // Filter chip strip
            item(key = "filter_strip") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(TaskFilter.entries) { filter ->
                        val selected = uiState.selectedFilter == filter
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectFilter(filter) },
                            leadingIcon = if (filter == TaskFilter.QUIET) {
                                {
                                    Icon(
                                        imageVector = Icons.Filled.Bedtime,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else null,
                            label = {
                                val text = if (filter == TaskFilter.MINE) {
                                    uiState.preferences.displayNameFor(uiState.preferences.effectiveRole)
                                } else {
                                    filter.label
                                }
                                Text(text)
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ),
                            modifier = Modifier.testTag("filter_chip_${filter.name.lowercase()}")
                        )
                    }
                }
            }

            // 4-Level House Floor Filter Strip
            item(key = "floor_filter_strip") {
                val floorOptions = listOf(
                    null,
                    HouseFloor.TOP_FLOOR,
                    HouseFloor.MAIN_FLOOR,
                    HouseFloor.SUB_MAIN,
                    HouseFloor.BASEMENT,
                    HouseFloor.EXTERIOR_GARAGE
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(floorOptions) { floor ->
                        val selected = uiState.selectedFloor == floor
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectFloor(floor) },
                            leadingIcon = if (floor == null) {
                                {
                                    Icon(
                                        imageVector = Icons.Filled.Layers,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            } else null,
                            label = { Text(floor?.shortLabel ?: "All Floors") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                            ),
                            modifier = Modifier.testTag(
                                if (floor == null) "floor_chip_all" else "floor_chip_${floor.name.lowercase()}"
                            )
                        )
                    }
                }
            }

            // Focus Mode Spotlight Card (1 highlighted task + Pick For Me shuffle)
            val spotlight = uiState.spotlightTask
            if (uiState.focusModeEnabled && spotlight != null) {
                item(key = "focus_spotlight") {
                    FocusSpotlightCard(
                        task = spotlight,
                        preferences = uiState.preferences,
                        todayEpochDay = uiState.todayEpochDay,
                        systemName = spotlight.systemId?.let { systemNameById[it] },
                        canShuffle = uiState.totalMatchingBeforeFocusCount > 1,
                        onComplete = { onCompleteTask(spotlight) },
                        onPickAnother = onPickForMe,
                        onSnoozeTomorrow = { onSnoozeTaskToTomorrow(spotlight) },
                        onRequestHandoff = { handoffTargetTask = spotlight },
                        onAcknowledgeHandoff = { onAcknowledgeHandoff(spotlight) },
                        onLongPressEdit = { editingTask = spotlight }
                    )
                }
            }

            // Section Title
            item(key = "section_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (uiState.focusModeEnabled && spotlight != null) {
                            "Up Next (Focus Preview)"
                        } else if (uiState.lowBatteryModeEnabled) {
                            "Survival Essentials"
                        } else {
                            "Chores & Routine Upkeep"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    val shownCount = uiState.todayTasks.size + if (spotlight != null) 1 else 0
                    Text(
                        text = if (uiState.focusModeEnabled && uiState.totalMatchingBeforeFocusCount > shownCount) {
                            "$shownCount of ${uiState.totalMatchingBeforeFocusCount}"
                        } else {
                            "$shownCount items"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (uiState.todayTasks.isEmpty() && spotlight == null) {
                item(key = "empty_tasks") {
                    EmptyCraftsmanCard(
                        icon = Icons.Filled.CheckCircle,
                        title = "All clear in this view",
                        subtitle = if (uiState.lowBatteryModeEnabled) {
                            "Every bare-minimum essential in this filter is handled. Rest up!"
                        } else {
                            "Switch filters or tap Add Task to schedule a new chore or 1980s home check."
                        }
                    )
                }
            } else {
                items(
                    items = uiState.todayTasks,
                    key = { it.id }
                ) { task ->
                    TaskCard(
                        task = task,
                        preferences = uiState.preferences,
                        todayEpochDay = uiState.todayEpochDay,
                        systemName = task.systemId?.let { systemNameById[it] },
                        onComplete = { onCompleteTask(task) },
                        onCycleAssignee = { onCycleAssignee(task) },
                        onSnoozeTomorrow = { onSnoozeTaskToTomorrow(task) },
                        onRequestHandoff = { handoffTargetTask = task },
                        onAcknowledgeHandoff = { onAcknowledgeHandoff(task) },
                        onLongPressEdit = { editingTask = task },
                        onDelete = if (!uiState.preferences.isServerConnected || task.isTemporary) {
                            { onDeleteTask(task.id) }
                        } else {
                            null
                        }
                    )
                }

                if (uiState.focusModeEnabled && uiState.totalMatchingBeforeFocusCount > (uiState.todayTasks.size + if (spotlight != null) 1 else 0)) {
                    item(key = "exit_focus_button") {
                        OutlinedButton(
                            onClick = onToggleFocusMode,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("exit_focus_show_all_button")
                        ) {
                            Text("Show all ${uiState.totalMatchingBeforeFocusCount} tasks")
                        }
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = { showAddDialog = true },
            icon = {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = stringResource(R.string.cd_add_task)
                )
            },
            text = { Text(if (uiState.preferences.isServerConnected) "Temp Task" else "Add Task") },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_task_fab")
        )
    }

    if (showAddDialog) {
        AddTaskDialog(
            preferences = uiState.preferences,
            systems = uiState.systems,
            initialFloor = uiState.selectedFloor ?: HouseFloor.WHOLE_HOME,
            onDismiss = { showAddDialog = false },
            onConfirm = { title, desc, cat, season, sysId, assignee, effort, cadence, tip, isQuiet, alternates, isTemp, floor, isSurvival, steps ->
                onAddTask(title, desc, cat, season, sysId, assignee, effort, cadence, tip, isQuiet, alternates, isTemp, floor, isSurvival, steps)
                showAddDialog = false
            }
        )
    }

    val pendingHandoff = handoffTargetTask
    if (pendingHandoff != null) {
        HandoffTaskDialog(
            task = pendingHandoff,
            preferences = uiState.preferences,
            onDismiss = { handoffTargetTask = null },
            onConfirm = { note ->
                onHandOffTask(pendingHandoff, note)
                handoffTargetTask = null
            }
        )
    }

    val pendingEdit = editingTask
    if (pendingEdit != null) {
        EditTaskDialog(
            task = pendingEdit,
            preferences = uiState.preferences,
            systems = uiState.systems,
            onDismiss = { editingTask = null },
            onConfirm = { title, desc, cat, season, sysId, assignee, effort, cadence, tip, isQuiet, alternates, floor, isSurvival, steps ->
                onUpdateTask(pendingEdit, title, desc, cat, season, sysId, assignee, effort, cadence, tip, isQuiet, alternates, floor, isSurvival, steps)
                editingTask = null
            }
        )
    }
}
