package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import com.example.R
import com.example.data.model.ColoradoSeason
import com.example.data.model.HomeSystemEntity
import com.example.data.model.HouseFloor
import com.example.data.model.HouseholdPreferences
import com.example.data.model.HouseholdTaskEntity
import com.example.data.model.PartnerRole
import com.example.data.model.ServiceLogEntity
import com.example.data.model.SupplyCategory
import com.example.data.model.SupplyItemEntity
import com.example.data.model.TaskCategory
import com.example.ui.components.AddServiceLogDialog
import com.example.ui.components.AddSupplyDialog
import com.example.ui.components.EditTaskDialog
import com.example.ui.components.EmptyCraftsmanCard
import com.example.ui.components.FloorBadge
import com.example.ui.components.ReceiptLightboxDialog
import com.example.ui.components.SystemEditorDialog
import com.example.ui.components.TaskCard
import com.example.ui.components.systemConditionColors
import com.example.ui.components.systemIconForKey
import com.example.ui.viewmodel.SystemDetailUiState
import com.example.util.DateUtils
import com.example.util.ReceiptImageUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SystemDetailScreen(
    detailState: SystemDetailUiState,
    allSystems: List<HomeSystemEntity>,
    preferences: HouseholdPreferences,
    todayEpochDay: Long,
    onNavigateBack: () -> Unit,
    onUpdateSystem: (HomeSystemEntity) -> Unit,
    onAddServiceLog: (
        systemId: Long,
        summary: String,
        costDollars: String,
        notes: String,
        vendorName: String,
        receiptPhotoBase64: String
    ) -> Unit,
    onDeleteServiceLog: (Long) -> Unit,
    onCompleteTask: (HouseholdTaskEntity) -> Unit,
    onCycleAssignee: (HouseholdTaskEntity) -> Unit,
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
    onToggleSupplyRestock: (SupplyItemEntity) -> Unit,
    onAddSupply: (
        name: String,
        category: SupplyCategory,
        specOrSize: String,
        quantityNote: String,
        systemId: Long?,
        needsRestock: Boolean
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val system = detailState.system
    var showEditDialog by remember { mutableStateOf(false) }
    var showAddLogDialog by remember { mutableStateOf(false) }
    var showAddSupplyDialog by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<HouseholdTaskEntity?>(null) }
    var previewReceiptLog by remember { mutableStateOf<ServiceLogEntity?>(null) }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Text(
                    text = system?.name ?: "System Details",
                    style = MaterialTheme.typography.titleLarge
                )
            },
            navigationIcon = {
                IconButton(
                    onClick = onNavigateBack,
                    modifier = Modifier.testTag("system_detail_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back)
                    )
                }
            },
            actions = {
                if (system != null) {
                    IconButton(
                        onClick = { showEditDialog = true },
                        modifier = Modifier.testTag("edit_system_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = "Edit system specs"
                        )
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background
            )
        )

        if (system == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                EmptyCraftsmanCard(
                    icon = Icons.Filled.Info,
                    title = "System not found",
                    subtitle = "Go back to the Systems list to select an appliance."
                )
            }
            return
        }

        val (badgeBg, badgeFg) = systemConditionColors(system.condition)

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("system_detail_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Specs & Watch Note Card
            item(key = "spec_card") {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = badgeBg,
                                modifier = Modifier.size(50.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = systemIconForKey(system.iconKey),
                                        contentDescription = null,
                                        tint = badgeFg,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = badgeBg
                                ) {
                                    Text(
                                        text = "${system.condition.badgeLabel} · ${system.installEra}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = badgeFg,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    FloorBadge(floor = system.houseFloor)
                                    Text(
                                        text = system.category,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        SpecFieldRow(label = "Model / Specs", value = system.modelOrSpec.ifBlank { "Tap edit icon to record model #" })
                        SpecFieldRow(label = "Filters & Supplies", value = system.filterOrSupplyNote.ifBlank { "No supply notes yet" })

                        if (system.safetyOrWatchNote.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.6f)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Shield,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = system.safetyOrWatchNote,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Linked Maintenance Tasks
            if (detailState.linkedTasks.isNotEmpty()) {
                item(key = "linked_tasks_header") {
                    Text(
                        text = "Scheduled Upkeep",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                items(
                    items = detailState.linkedTasks,
                    key = { "linked_${it.id}" }
                ) { task ->
                    TaskCard(
                        task = task,
                        preferences = preferences,
                        todayEpochDay = todayEpochDay,
                        systemName = null,
                        onComplete = { onCompleteTask(task) },
                        onCycleAssignee = { onCycleAssignee(task) },
                        onLongPressEdit = { editingTask = task }
                    )
                }
            }

            // Linked Supplies & Consumables Card
            item(key = "linked_supplies_section") {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("system_linked_supplies_card")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Inventory2,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Linked Supplies",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            OutlinedButton(
                                onClick = { showAddSupplyDialog = true },
                                modifier = Modifier.testTag("system_add_supply_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Add,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Add Supply")
                            }
                        }

                        if (detailState.linkedSupplies.isEmpty()) {
                            Text(
                                text = "No consumables linked yet. Add filters, salt bags, or replacement parts to flag them low in 1 tap.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            detailState.linkedSupplies.forEach { supply ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = supply.name,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        if (supply.specOrSize.isNotBlank()) {
                                            Text(
                                                text = supply.specOrSize,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Surface(
                                        onClick = { onToggleSupplyRestock(supply) },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (supply.needsRestock) {
                                            MaterialTheme.colorScheme.secondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                        },
                                        modifier = Modifier.testTag("system_supply_toggle_${supply.id}")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (supply.needsRestock) Icons.Filled.WarningAmber else Icons.Filled.Check,
                                                contentDescription = null,
                                                tint = if (supply.needsRestock) {
                                                    MaterialTheme.colorScheme.onSecondaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.onPrimaryContainer
                                                },
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = if (supply.needsRestock) "Running Low" else "Stocked",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (supply.needsRestock) {
                                                    MaterialTheme.colorScheme.onSecondaryContainer
                                                } else {
                                                    MaterialTheme.colorScheme.onPrimaryContainer
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Service Logbook Header + Total Spend + Add Button
            item(key = "logs_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Service & Repair Log",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        if (detailState.totalSpendCents > 0) {
                            Text(
                                text = "Logged spend: ${DateUtils.formatCurrency(detailState.totalSpendCents)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Button(
                        onClick = { showAddLogDialog = true },
                        modifier = Modifier.testTag("add_service_log_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Log Service")
                    }
                }
            }

            if (detailState.serviceLogs.isEmpty()) {
                item(key = "empty_logs") {
                    EmptyCraftsmanCard(
                        icon = Icons.Filled.History,
                        title = "No service logs yet",
                        subtitle = "Log filter changes, salt refills, repairs, receipts, or contractor visits so you always know what was done."
                    )
                }
            } else {
                items(
                    items = detailState.serviceLogs,
                    key = { "log_${it.id}" }
                ) { entry ->
                    ServiceLogCard(
                        entry = entry,
                        preferences = preferences,
                        onPreviewReceipt = { previewReceiptLog = entry },
                        onDelete = { onDeleteServiceLog(entry.id) }
                    )
                }
            }
        }
    }

    if (showEditDialog && system != null) {
        SystemEditorDialog(
            existing = system,
            onDismiss = { showEditDialog = false },
            onSave = { name, cat, cond, era, model, filter, safety, floor ->
                onUpdateSystem(
                    system.copy(
                        name = name.trim(),
                        category = cat.trim(),
                        condition = cond,
                        installEra = era.trim(),
                        modelOrSpec = model.trim(),
                        filterOrSupplyNote = filter.trim(),
                        safetyOrWatchNote = safety.trim(),
                        houseFloor = floor
                    )
                )
                showEditDialog = false
            }
        )
    }

    if (showAddLogDialog && system != null) {
        AddServiceLogDialog(
            systemName = system.name,
            onDismiss = { showAddLogDialog = false },
            onSave = { summary, cost, notes, vendorName, receiptPhotoBase64 ->
                onAddServiceLog(system.id, summary, cost, notes, vendorName, receiptPhotoBase64)
                showAddLogDialog = false
            }
        )
    }

    if (showAddSupplyDialog && system != null) {
        AddSupplyDialog(
            systems = allSystems,
            initialSystemId = system.id,
            onDismiss = { showAddSupplyDialog = false },
            onSave = { name, cat, spec, qty, sysId, needsRestock ->
                onAddSupply(name, cat, spec, qty, sysId, needsRestock)
                showAddSupplyDialog = false
            }
        )
    }

    val activeReceipt = previewReceiptLog
    if (activeReceipt != null && activeReceipt.receiptPhotoBase64.isNotBlank()) {
        ReceiptLightboxDialog(
            title = activeReceipt.summary,
            receiptPhotoBase64 = activeReceipt.receiptPhotoBase64,
            onDismiss = { previewReceiptLog = null }
        )
    }

    val pendingTaskEdit = editingTask
    if (pendingTaskEdit != null) {
        EditTaskDialog(
            task = pendingTaskEdit,
            preferences = preferences,
            systems = allSystems,
            onDismiss = { editingTask = null },
            onConfirm = { title, desc, cat, season, sysId, assignee, effort, cadence, tip, isQuiet, alternates, floor, isSurvival, steps ->
                onUpdateTask(pendingTaskEdit, title, desc, cat, season, sysId, assignee, effort, cadence, tip, isQuiet, alternates, floor, isSurvival, steps)
                editingTask = null
            }
        )
    }
}

@Composable
private fun SpecFieldRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun ServiceLogCard(
    entry: ServiceLogEntity,
    preferences: HouseholdPreferences,
    onPreviewReceipt: () -> Unit,
    onDelete: () -> Unit
) {
    val receiptBitmap = remember(entry.receiptPhotoBase64) {
        ReceiptImageUtils.decodeReceiptBitmap(entry.receiptPhotoBase64)
    }
    val vendorLabel = entry.vendorName.ifBlank { "DIY" }

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("service_log_card_${entry.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${DateUtils.formatShortDate(entry.performedEpochDay)} · ${preferences.displayNameFor(entry.performedBy)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                    ) {
                        Text(
                            text = vendorLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = DateUtils.formatCurrency(entry.costCents),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Delete log entry",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = entry.summary,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (entry.notes.isNotBlank()) {
                        Text(
                            text = entry.notes,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (receiptBitmap != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .size(58.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onPreviewReceipt)
                            .testTag("service_log_receipt_thumb_${entry.id}")
                    ) {
                        Image(
                            bitmap = receiptBitmap,
                            contentDescription = "Tap to view receipt photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                } else if (entry.receiptPhotoBase64.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ReceiptLong,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Text("Receipt", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}
