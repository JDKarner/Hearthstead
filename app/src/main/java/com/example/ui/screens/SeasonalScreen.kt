package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ColoradoSeason
import com.example.data.model.HouseFloor
import com.example.data.model.HouseholdTaskEntity
import com.example.data.model.PartnerRole
import com.example.data.model.TaskCategory
import com.example.ui.components.AddTaskDialog
import com.example.ui.components.EditTaskDialog
import com.example.ui.components.EmptyCraftsmanCard
import com.example.ui.components.FloorBadge
import com.example.ui.components.partnerContainerColor
import com.example.ui.components.partnerOnContainerColor
import com.example.ui.viewmodel.HearthsteadUiState
import com.example.util.DateUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SeasonalScreen(
    uiState: HearthsteadUiState,
    onSelectSeason: (ColoradoSeason) -> Unit,
    onCompleteSeasonalTask: (HouseholdTaskEntity) -> Unit,
    onCycleAssignee: (HouseholdTaskEntity) -> Unit,
    onResetSeason: (ColoradoSeason) -> Unit,
    onAddSeasonalTask: (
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
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<HouseholdTaskEntity?>(null) }
    val currentSeason = remember { DateUtils.currentColoradoSeason() }
    val selectedSeason = uiState.selectedSeason
    val seasonTasks = remember(uiState.allTasks, selectedSeason) {
        uiState.allTasks.filter { it.season == selectedSeason }
    }
    val completedCount = seasonTasks.count { it.isSeasonalDoneThisCycle }
    val progress = if (seasonTasks.isEmpty()) 0f else completedCount.toFloat() / seasonTasks.size.toFloat()
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessLow),
        label = "seasonal_progress"
    )

    PullToRefreshBox(
        isRefreshing = uiState.isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier.fillMaxSize()
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("seasonal_checklist_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "seasonal_header") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "MISSION VIEJO · 1980s TRI-LEVEL PLAYBOOK",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = "Seasonal Maintenance",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "Tailored for Aurora Water rules (Oct 15–Apr 30), clay soil, vinyl/aluminum hail checks, and tri-level airflow.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // 4-Season Craftsman Switcher
            item(key = "season_selector") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ColoradoSeason.entries.forEach { season ->
                        val isSelected = season == selectedSeason
                        val isCurrent = season == currentSeason
                        Surface(
                            onClick = { onSelectSeason(season) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("season_tab_${season.name.lowercase()}")
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = season.displayName,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                )
                                if (isCurrent) {
                                    Text(
                                        text = "Now",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Progress Summary Card
            item(key = "season_progress") {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(64.dp)) {
                            CircularProgressIndicator(
                                progress = { animatedProgress },
                                modifier = Modifier.fillMaxSize(),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                strokeWidth = 6.dp
                            )
                            Text(
                                text = "$completedCount/${seasonTasks.size}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${selectedSeason.displayName} in Aurora",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = selectedSeason.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (completedCount > 0) {
                                Spacer(modifier = Modifier.height(6.dp))
                                TextButton(
                                    onClick = { onResetSeason(selectedSeason) },
                                    contentPadding = PaddingValues(0.dp),
                                    modifier = Modifier.testTag("reset_season_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Refresh,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Start fresh for next ${selectedSeason.displayName}")
                                }
                            }
                        }
                    }
                }
            }

            if (seasonTasks.isEmpty()) {
                item(key = "empty_season") {
                    EmptyCraftsmanCard(
                        icon = Icons.Filled.CheckCircle,
                        title = "No ${selectedSeason.displayName} items yet",
                        subtitle = "Add a seasonal checklist item tailored to your home."
                    )
                }
            } else {
                items(
                    items = seasonTasks,
                    key = { it.id }
                ) { task ->
                    SeasonalTaskCard(
                        task = task,
                        preferences = uiState.preferences,
                        onComplete = { onCompleteSeasonalTask(task) },
                        onCycleAssignee = { onCycleAssignee(task) },
                        onLongPressEdit = { editingTask = task }
                    )
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = { showAddDialog = true },
            icon = { Icon(imageVector = Icons.Filled.Add, contentDescription = "Add seasonal task") },
            text = { Text(if (uiState.preferences.isServerConnected) "Temp Task" else "Add Seasonal") },
            containerColor = MaterialTheme.colorScheme.secondary,
            contentColor = MaterialTheme.colorScheme.onSecondary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_seasonal_fab")
        )
    }

    if (showAddDialog) {
        AddTaskDialog(
            preferences = uiState.preferences,
            systems = uiState.systems,
            initialCategory = TaskCategory.SEASONAL_AURORA,
            initialSeason = selectedSeason,
            onDismiss = { showAddDialog = false },
            onConfirm = { title, desc, cat, season, sysId, assignee, effort, cadence, tip, isQuiet, alternates, isTemp, floor, isSurvival, steps ->
                onAddSeasonalTask(title, desc, cat, season ?: selectedSeason, sysId, assignee, effort, cadence, tip, isQuiet, alternates, isTemp, floor, isSurvival, steps)
                showAddDialog = false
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SeasonalTaskCard(
    task: HouseholdTaskEntity,
    preferences: com.example.data.model.HouseholdPreferences,
    onComplete: () -> Unit,
    onCycleAssignee: () -> Unit,
    onLongPressEdit: () -> Unit
) {
    val done = task.isSeasonalDoneThisCycle
    val haptics = LocalHapticFeedback.current
    val cardShape = MaterialTheme.shapes.medium

    Surface(
        shape = cardShape,
        color = if (done) {
            MaterialTheme.colorScheme.surfaceContainerLow
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (done) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(cardShape)
            .combinedClickable(
                onClick = {},
                onLongClickLabel = "Edit task",
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongPressEdit()
                }
            )
            .testTag("seasonal_card_${task.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    if (task.houseFloor != HouseFloor.WHOLE_HOME) {
                        FloorBadge(floor = task.houseFloor)
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                    )
                    if (task.description.isNotBlank()) {
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = task.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (done) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = "Completed",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier
                                .padding(6.dp)
                                .size(18.dp)
                        )
                    }
                }
            }

            if (task.auroraTip.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lightbulb,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = task.auroraTip,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = partnerContainerColor(task.assignee),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onCycleAssignee)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SwapHoriz,
                            contentDescription = "Assign partner",
                            tint = partnerOnContainerColor(task.assignee),
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = preferences.displayNameFor(task.assignee),
                            style = MaterialTheme.typography.labelMedium,
                            color = partnerOnContainerColor(task.assignee)
                        )
                    }
                }

                if (done && task.lastCompletedEpochDay != null) {
                    Text(
                        text = "Logged ${DateUtils.formatShortDate(task.lastCompletedEpochDay)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                } else {
                    OutlinedButton(
                        onClick = onComplete,
                        modifier = Modifier.testTag("complete_seasonal_${task.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Complete (+${task.effortPoints}pt)")
                    }
                }
            }
        }
    }
}
