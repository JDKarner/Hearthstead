package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.core.content.ContextCompat
import com.example.data.model.ColoradoSeason
import com.example.data.model.HomeSystemEntity
import com.example.data.model.HouseFloor
import com.example.data.model.HouseholdPreferences
import com.example.data.model.HouseholdTaskEntity
import com.example.data.model.PartnerRole
import com.example.data.model.SystemCondition
import com.example.data.model.TaskCategory
import com.example.data.model.ThemeMode
import com.example.data.repository.SyncUiStatus
import com.example.util.ReceiptImageUtils
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddTaskDialog(
    preferences: HouseholdPreferences,
    systems: List<HomeSystemEntity>,
    initialCategory: TaskCategory = TaskCategory.WEEKLY_CHORE,
    initialSeason: ColoradoSeason? = null,
    initialSystemId: Long? = null,
    initialFloor: HouseFloor = HouseFloor.WHOLE_HOME,
    onDismiss: () -> Unit,
    onConfirm: (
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
    ) -> Unit
) {
    val forceTempMode = preferences.isServerConnected
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(initialCategory) }
    var season by remember { mutableStateOf(initialSeason) }
    var selectedSystemId by remember { mutableStateOf(initialSystemId) }
    var houseFloor by remember { mutableStateOf(initialFloor) }
    var assignee by remember { mutableStateOf(preferences.effectiveRole) }
    var effortPoints by remember { mutableIntStateOf(2) }
    var cadenceInput by remember { mutableStateOf(if (initialCategory == TaskCategory.DAILY_CHORE) "1" else "7") }
    var auroraTip by remember { mutableStateOf("") }
    var isQuietAfterBedtime by remember { mutableStateOf(preferences.effectiveRole == PartnerRole.PARTNER_2) }
    var alternatesPartners by remember { mutableStateOf(false) }
    var isTemporary by remember(forceTempMode) { mutableStateOf(forceTempMode) }
    var isSurvivalEssential by remember { mutableStateOf(false) }
    var microSteps by remember { mutableStateOf("") }
    var showError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (forceTempMode) "Add Temporary Task" else "Add Chore or Maintenance",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (forceTempMode) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "One-off task — archives when checked off. Your Admin can promote it to permanent and set a repeat schedule in the LAN WebUI.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        if (showError && it.isNotBlank()) showError = false
                    },
                    label = { Text("Task title *") },
                    placeholder = { Text("e.g., Check garage door weatherstrip") },
                    isError = showError,
                    supportingText = if (showError) {
                        { Text("Please enter a short task name") }
                    } else null,
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_task_title_input")
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Quick instructions (optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Category", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TaskCategory.entries.forEach { option ->
                        FilterChip(
                            selected = category == option,
                            onClick = {
                                category = option
                                if (option == TaskCategory.SEASONAL_AURORA && season == null) {
                                    season = ColoradoSeason.FALL
                                } else if (option != TaskCategory.SEASONAL_AURORA) {
                                    season = null
                                }
                                cadenceInput = when (option) {
                                    TaskCategory.DAILY_CHORE -> "1"
                                    TaskCategory.WEEKLY_CHORE -> "7"
                                    TaskCategory.SYSTEM_MAINTENANCE -> "30"
                                    TaskCategory.SEASONAL_AURORA -> "365"
                                }
                            },
                            label = { Text(option.displayName) }
                        )
                    }
                }

                if (category == TaskCategory.SEASONAL_AURORA) {
                    Text("Aurora Season", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ColoradoSeason.entries.forEach { s ->
                            FilterChip(
                                selected = season == s,
                                onClick = { season = s },
                                label = { Text(s.displayName) }
                            )
                        }
                    }
                }

                if (category == TaskCategory.SYSTEM_MAINTENANCE && systems.isNotEmpty()) {
                    Text("Link to Home System (optional)", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        systems.forEach { sys ->
                            FilterChip(
                                selected = selectedSystemId == sys.id,
                                onClick = {
                                    val nextId = if (selectedSystemId == sys.id) null else sys.id
                                    selectedSystemId = nextId
                                    if (nextId != null && sys.houseFloor != HouseFloor.WHOLE_HOME) {
                                        houseFloor = sys.houseFloor
                                    }
                                },
                                label = { Text(sys.name) }
                            )
                        }
                    }
                }

                Text("House Level / Floor", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HouseFloor.entries.forEach { floor ->
                        FilterChip(
                            selected = houseFloor == floor,
                            onClick = { houseFloor = floor },
                            label = { Text(floor.shortLabel) }
                        )
                    }
                }

                Text("Assign to", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val assignableRoles = if (!preferences.youngChildHelperEnabled || preferences.effectiveRole == PartnerRole.CHILD) {
                        PartnerRole.entries
                    } else {
                        listOf(PartnerRole.PARTNER_1, PartnerRole.PARTNER_2, PartnerRole.UNASSIGNED)
                    }
                    assignableRoles.forEach { role ->
                        FilterChip(
                            selected = assignee == role,
                            onClick = {
                                assignee = role
                                if (role == PartnerRole.PARTNER_2) {
                                    isQuietAfterBedtime = true
                                }
                            },
                            label = { Text(preferences.displayNameFor(role)) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Quiet after bedtime",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(
                            text = "Safe to do on weeknights while child sleeps",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = isQuietAfterBedtime,
                        onCheckedChange = { isQuietAfterBedtime = it },
                        modifier = Modifier.testTag("add_task_quiet_switch")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Low-Battery Survival Essential",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(
                            text = "Stays visible during Low-Battery Day mode",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = isSurvivalEssential,
                        onCheckedChange = { isSurvivalEssential = it },
                        modifier = Modifier.testTag("add_task_survival_switch")
                    )
                }

                if (!forceTempMode) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "One-off temporary task",
                                style = MaterialTheme.typography.labelLarge
                            )
                            Text(
                                text = "Archives after completion instead of repeating",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = isTemporary,
                            onCheckedChange = { isTemporary = it },
                            modifier = Modifier.testTag("add_task_temp_switch")
                        )
                    }
                }

                if (!isTemporary) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Alternate ${preferences.displayNameFor(PartnerRole.PARTNER_1)} & ${preferences.displayNameFor(PartnerRole.PARTNER_2)}",
                                style = MaterialTheme.typography.labelLarge
                            )
                            Text(
                                text = "Automatically flips to the other partner after completion",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = alternatesPartners,
                            onCheckedChange = { alternatesPartners = it },
                            modifier = Modifier.testTag("add_task_alternates_switch")
                        )
                    }
                }

                Text("Effort Weight (for Weekly Balance)", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1 to "Quick (1)", 2 to "Medium (2)", 3 to "Heavy (3)").forEach { (pts, label) ->
                        FilterChip(
                            selected = effortPoints == pts,
                            onClick = { effortPoints = pts },
                            label = { Text(label) }
                        )
                    }
                }

                if (!isTemporary) {
                    OutlinedTextField(
                        value = cadenceInput,
                        onValueChange = { cadenceInput = it.filter { c -> c.isDigit() } },
                        label = { Text("Repeat every (days)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = microSteps,
                    onValueChange = { microSteps = it },
                    label = { Text("Micro-Step Checklist (optional, 1 per line)") },
                    placeholder = { Text("Grab basket\nSweep flat surfaces\nReturn obvious items") },
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_task_micro_steps_input")
                )

                OutlinedTextField(
                    value = auroraTip,
                    onValueChange = { auroraTip = it },
                    label = { Text("Homeowner tip or reminder (optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isBlank()) {
                        showError = true
                    } else {
                        val cadence = cadenceInput.toIntOrNull()?.coerceAtLeast(1) ?: 7
                        onConfirm(
                            title,
                            description,
                            category,
                            season,
                            selectedSystemId,
                            assignee,
                            effortPoints,
                            cadence,
                            auroraTip,
                            isQuietAfterBedtime,
                            if (isTemporary) false else alternatesPartners,
                            isTemporary,
                            houseFloor,
                            isSurvivalEssential,
                            microSteps
                        )
                    }
                },
                modifier = Modifier.testTag("confirm_add_task_button")
            ) {
                Text(if (isTemporary) "Add Temp Task" else "Save Task")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditTaskDialog(
    task: HouseholdTaskEntity,
    preferences: HouseholdPreferences,
    systems: List<HomeSystemEntity>,
    onDismiss: () -> Unit,
    onConfirm: (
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
    ) -> Unit
) {
    var title by remember(task.id) { mutableStateOf(task.title) }
    var description by remember(task.id) { mutableStateOf(task.description) }
    var category by remember(task.id) { mutableStateOf(task.category) }
    var season by remember(task.id) { mutableStateOf(task.season) }
    var selectedSystemId by remember(task.id) { mutableStateOf(task.systemId) }
    var houseFloor by remember(task.id) { mutableStateOf(task.houseFloor) }
    var assignee by remember(task.id) { mutableStateOf(task.assignee) }
    var effortPoints by remember(task.id) { mutableIntStateOf(task.effortPoints.coerceIn(1, 3)) }
    var cadenceInput by remember(task.id) { mutableStateOf(task.cadenceDays.coerceAtLeast(1).toString()) }
    var auroraTip by remember(task.id) { mutableStateOf(task.auroraTip) }
    var isQuietAfterBedtime by remember(task.id) { mutableStateOf(task.isQuietAfterBedtime) }
    var alternatesPartners by remember(task.id) { mutableStateOf(task.alternatesPartners) }
    var isSurvivalEssential by remember(task.id) { mutableStateOf(task.isSurvivalEssential) }
    var microSteps by remember(task.id) { mutableStateOf(task.microSteps) }
    var showError by remember(task.id) { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("edit_task_dialog"),
        title = {
            Text(
                text = "Edit Task",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (preferences.isServerConnected) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Edits sync to all family phones. Previous states are saved automatically in the LAN Admin WebUI in case a change needs to be reverted.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        if (showError && it.isNotBlank()) showError = false
                    },
                    label = { Text("Task title *") },
                    isError = showError,
                    supportingText = if (showError) {
                        { Text("Please enter a short task name") }
                    } else null,
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_task_title_input")
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Quick instructions (optional)") },
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_task_description_input")
                )

                Text("Category", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    TaskCategory.entries.forEach { option ->
                        FilterChip(
                            selected = category == option,
                            onClick = {
                                category = option
                                if (option == TaskCategory.SEASONAL_AURORA && season == null) {
                                    season = ColoradoSeason.FALL
                                } else if (option != TaskCategory.SEASONAL_AURORA) {
                                    season = null
                                }
                            },
                            label = { Text(option.displayName) }
                        )
                    }
                }

                if (category == TaskCategory.SEASONAL_AURORA) {
                    Text("Aurora Season", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ColoradoSeason.entries.forEach { s ->
                            FilterChip(
                                selected = season == s,
                                onClick = { season = s },
                                label = { Text(s.displayName) }
                            )
                        }
                    }
                }

                if ((category == TaskCategory.SYSTEM_MAINTENANCE || selectedSystemId != null) && systems.isNotEmpty()) {
                    Text("Link to Home System (optional)", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        systems.forEach { sys ->
                            FilterChip(
                                selected = selectedSystemId == sys.id,
                                onClick = {
                                    selectedSystemId = if (selectedSystemId == sys.id) null else sys.id
                                },
                                label = { Text(sys.name) }
                            )
                        }
                    }
                }

                Text("House Level / Floor", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HouseFloor.entries.forEach { floor ->
                        FilterChip(
                            selected = houseFloor == floor,
                            onClick = { houseFloor = floor },
                            label = { Text(floor.shortLabel) }
                        )
                    }
                }

                Text("Assign to", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val assignableRoles = if (!preferences.youngChildHelperEnabled || preferences.effectiveRole == PartnerRole.CHILD || assignee == PartnerRole.CHILD) {
                        PartnerRole.entries
                    } else {
                        listOf(PartnerRole.PARTNER_1, PartnerRole.PARTNER_2, PartnerRole.UNASSIGNED)
                    }
                    assignableRoles.forEach { role ->
                        FilterChip(
                            selected = assignee == role,
                            onClick = { assignee = role },
                            label = { Text(preferences.displayNameFor(role)) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Quiet after bedtime",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(
                            text = "Safe to do on weeknights while child sleeps",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = isQuietAfterBedtime,
                        onCheckedChange = { isQuietAfterBedtime = it },
                        modifier = Modifier.testTag("edit_task_quiet_switch")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Low-Battery Survival Essential",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(
                            text = "Stays visible during Low-Battery Day mode",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = isSurvivalEssential,
                        onCheckedChange = { isSurvivalEssential = it },
                        modifier = Modifier.testTag("edit_task_survival_switch")
                    )
                }

                if (!task.isTemporary) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Alternate ${preferences.displayNameFor(PartnerRole.PARTNER_1)} & ${preferences.displayNameFor(PartnerRole.PARTNER_2)}",
                                style = MaterialTheme.typography.labelLarge
                            )
                            Text(
                                text = "Automatically flips to the other partner after completion",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = alternatesPartners,
                            onCheckedChange = { alternatesPartners = it },
                            modifier = Modifier.testTag("edit_task_alternates_switch")
                        )
                    }
                }

                Text("Effort Weight (for Weekly Balance)", style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1 to "Quick (1)", 2 to "Medium (2)", 3 to "Heavy (3)").forEach { (pts, label) ->
                        FilterChip(
                            selected = effortPoints == pts,
                            onClick = { effortPoints = pts },
                            label = { Text(label) }
                        )
                    }
                }

                if (!task.isTemporary) {
                    OutlinedTextField(
                        value = cadenceInput,
                        onValueChange = { cadenceInput = it.filter { c -> c.isDigit() } },
                        label = { Text("Repeat every (days)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("edit_task_cadence_input")
                    )
                }

                OutlinedTextField(
                    value = microSteps,
                    onValueChange = { microSteps = it },
                    label = { Text("Micro-Step Checklist (optional, 1 per line)") },
                    placeholder = { Text("Grab basket\nSweep flat surfaces\nReturn obvious items") },
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_task_micro_steps_input")
                )

                OutlinedTextField(
                    value = auroraTip,
                    onValueChange = { auroraTip = it },
                    label = { Text("Homeowner tip or reminder (optional)") },
                    maxLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_task_tip_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isBlank()) {
                        showError = true
                    } else {
                        val cadence = cadenceInput.toIntOrNull()?.coerceAtLeast(1) ?: task.cadenceDays.coerceAtLeast(1)
                        onConfirm(
                            title,
                            description,
                            category,
                            season,
                            selectedSystemId,
                            assignee,
                            effortPoints,
                            cadence,
                            auroraTip,
                            isQuietAfterBedtime,
                            if (task.isTemporary) false else alternatesPartners,
                            houseFloor,
                            isSurvivalEssential,
                            microSteps
                        )
                    }
                },
                modifier = Modifier.testTag("confirm_edit_task_button")
            ) {
                Text("Save Changes")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SystemEditorDialog(
    existing: HomeSystemEntity?,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        category: String,
        condition: SystemCondition,
        installEra: String,
        modelOrSpec: String,
        filterOrSupplyNote: String,
        safetyOrWatchNote: String,
        houseFloor: HouseFloor
    ) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name ?: "") }
    var category by remember { mutableStateOf(existing?.category ?: "Home System") }
    var condition by remember { mutableStateOf(existing?.condition ?: SystemCondition.NEW) }
    var houseFloor by remember { mutableStateOf(existing?.houseFloor ?: HouseFloor.WHOLE_HOME) }
    var installEra by remember { mutableStateOf(existing?.installEra ?: "") }
    var modelOrSpec by remember { mutableStateOf(existing?.modelOrSpec ?: "") }
    var filterOrSupply by remember { mutableStateOf(existing?.filterOrSupplyNote ?: "") }
    var safetyOrWatch by remember { mutableStateOf(existing?.safetyOrWatchNote ?: "") }
    var showError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (existing == null) "Add Home System" else "Edit ${existing.name}",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        if (showError && it.isNotBlank()) showError = false
                    },
                    label = { Text("System or Appliance Name *") },
                    isError = showError,
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("system_name_input")
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Category (e.g., HVAC, Kitchen, Plumbing)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Condition Status", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SystemCondition.entries.forEach { cond ->
                        FilterChip(
                            selected = condition == cond,
                            onClick = { condition = cond },
                            label = { Text(cond.badgeLabel) }
                        )
                    }
                }
                Text("House Level / Floor", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HouseFloor.entries.forEach { floor ->
                        FilterChip(
                            selected = houseFloor == floor,
                            onClick = { houseFloor = floor },
                            label = { Text(floor.shortLabel) }
                        )
                    }
                }
                OutlinedTextField(
                    value = installEra,
                    onValueChange = { installEra = it },
                    label = { Text("Age / Install Era") },
                    placeholder = { Text("e.g., 2024 New, 2000s Aging, 1980s Original") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = modelOrSpec,
                    onValueChange = { modelOrSpec = it },
                    label = { Text("Model #, Serial, or Size") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = filterOrSupply,
                    onValueChange = { filterOrSupply = it },
                    label = { Text("Filter / Salt / Consumable Note") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = safetyOrWatch,
                    onValueChange = { safetyOrWatch = it },
                    label = { Text("Safety or Watch Notes") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isBlank()) {
                        showError = true
                    } else {
                        onSave(name, category, condition, installEra, modelOrSpec, filterOrSupply, safetyOrWatch, houseFloor)
                    }
                },
                modifier = Modifier.testTag("confirm_save_system_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun AddServiceLogDialog(
    systemName: String,
    onDismiss: () -> Unit,
    onSave: (
        summary: String,
        costDollars: String,
        notes: String,
        vendorName: String,
        receiptPhotoBase64: String
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var summary by remember { mutableStateOf("") }
    var cost by remember { mutableStateOf("") }
    var vendorName by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    var receiptBase64 by remember { mutableStateOf("") }
    var encodingPhoto by remember { mutableStateOf(false) }
    var photoError by remember { mutableStateOf<String?>(null) }
    var showError by remember { mutableStateOf(false) }

    val receiptPreview = remember(receiptBase64) {
        ReceiptImageUtils.decodeReceiptBitmap(receiptBase64)
    }

    // Zero-permission Android Photo Picker (Play policy compliant)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            encodingPhoto = true
            photoError = null
            scope.launch {
                val encoded = ReceiptImageUtils.encodeReceiptThumbnail(context, uri)
                encodingPhoto = false
                if (encoded != null) {
                    receiptBase64 = encoded
                } else {
                    photoError = "Could not compress receipt photo. Try another image."
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Log Service · $systemName",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = summary,
                    onValueChange = {
                        summary = it
                        if (showError && it.isNotBlank()) showError = false
                    },
                    label = { Text("What was done? *") },
                    placeholder = { Text("e.g., Added two 40 lb bags of salt pellets") },
                    isError = showError,
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("service_log_summary_input")
                )
                OutlinedTextField(
                    value = vendorName,
                    onValueChange = { vendorName = it },
                    label = { Text("Vendor / Contractor (blank = DIY)") },
                    placeholder = { Text("e.g., Mile High Chimney Sweep or DIY") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("service_log_vendor_input")
                )
                OutlinedTextField(
                    value = cost,
                    onValueChange = { cost = it },
                    label = { Text("Cost in USD (optional)") },
                    placeholder = { Text("0.00") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes, parts, or warranty details") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                // Receipt photo attachment via Android Photo Picker
                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    enabled = !encodingPhoto,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("attach_receipt_photo_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.AddAPhoto,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                    Text(
                        text = when {
                            encodingPhoto -> "Compressing receipt…"
                            receiptBase64.isNotBlank() -> "Replace Receipt Photo"
                            else -> "Attach Receipt Photo"
                        }
                    )
                }

                if (photoError != null) {
                    Text(
                        text = photoError ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                if (receiptPreview != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Image(
                            bitmap = receiptPreview,
                            contentDescription = "Attached receipt thumbnail",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                        Text(
                            text = "Receipt attached (compressed for sync)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { receiptBase64 = "" }) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Remove receipt photo"
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (summary.isBlank()) {
                        showError = true
                    } else {
                        onSave(summary, cost, notes, vendorName, receiptBase64)
                    }
                },
                enabled = !encodingPhoto,
                modifier = Modifier.testTag("confirm_add_service_log_button")
            ) {
                Text("Add Log")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddToddlerChoreDialog(
    onDismiss: () -> Unit,
    onSave: (title: String, encouragement: String, iconKey: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var encouragement by remember { mutableStateOf("Awesome helper!") }
    var iconKey by remember { mutableStateOf("toys") }
    var showError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "New Mini Helper Chore",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it
                        if (showError && it.isNotBlank()) showError = false
                    },
                    label = { Text("Simple 3-year-old task *") },
                    placeholder = { Text("e.g., Put shoes by the door") },
                    isError = showError,
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("toddler_chore_title_input")
                )
                OutlinedTextField(
                    value = encouragement,
                    onValueChange = { encouragement = it },
                    label = { Text("Cheer message") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Icon", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        "toys" to "Toys",
                        "laundry" to "Clothes",
                        "books" to "Books",
                        "plants" to "Plants",
                        "wipe" to "Wipe",
                        "socks" to "Sparkle"
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = iconKey == key,
                            onClick = { iconKey = key },
                            label = { Text(label) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isBlank()) showError = true else onSave(title, encouragement, iconKey)
                },
                modifier = Modifier.testTag("confirm_add_toddler_chore_button")
            ) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HouseholdSettingsDialog(
    preferences: HouseholdPreferences,
    onDismiss: () -> Unit,
    onOpenServerSync: () -> Unit,
    onSave: (
        partner1Name: String,
        partner2Name: String,
        childName: String,
        toddlerName: String,
        weeklyStarGoal: Int,
        weeklyRewardTitle: String,
        youngChildHelperEnabled: Boolean,
        themeMode: ThemeMode
    ) -> Unit,
    onSaveReminders: (
        remindersEnabled: Boolean,
        morningNudgeEnabled: Boolean,
        eveningLaunchpadNudgeEnabled: Boolean,
        safetyAlertNudgeEnabled: Boolean
    ) -> Unit = { _, _, _, _ -> }
) {
    val context = LocalContext.current
    var p1 by remember { mutableStateOf(preferences.partner1Name) }
    var p2 by remember { mutableStateOf(preferences.partner2Name) }
    var childName by remember { mutableStateOf(preferences.childName) }
    var toddler by remember { mutableStateOf(preferences.toddlerName) }
    var starGoal by remember { mutableFloatStateOf(preferences.weeklyStarGoal.toFloat()) }
    var reward by remember { mutableStateOf(preferences.weeklyRewardTitle) }
    var youngChildHelperEnabled by remember { mutableStateOf(preferences.youngChildHelperEnabled) }
    var themeMode by remember { mutableStateOf(preferences.themeMode) }

    var remindersEnabled by remember { mutableStateOf(preferences.remindersEnabled) }
    var morningNudgeEnabled by remember { mutableStateOf(preferences.morningNudgeEnabled) }
    var eveningLaunchpadNudgeEnabled by remember { mutableStateOf(preferences.eveningLaunchpadNudgeEnabled) }
    var safetyAlertNudgeEnabled by remember { mutableStateOf(preferences.safetyAlertNudgeEnabled) }
    var permissionNotice by remember { mutableStateOf<String?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            remindersEnabled = true
            permissionNotice = null
        } else {
            remindersEnabled = false
            permissionNotice = "Notification permission denied. Enable notifications in system settings to receive gentle nudges."
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Household Settings",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenServerSync,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_open_server_sync_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.CloudSync,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                    Text(
                        if (preferences.isServerConnected) {
                            "Self-Hosted Sync · Connected (${preferences.authenticatedUsername})"
                        } else {
                            "Connect Self-Hosted Unraid / Docker Server"
                        }
                    )
                }

                if (preferences.isServerConnected) {
                    Text(
                        text = "Partner & child usernames sync from your LAN Admin WebUI (port 3481).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                OutlinedTextField(
                    value = p1,
                    onValueChange = { p1 = it },
                    enabled = !preferences.isServerConnected,
                    label = { Text("Partner 1 Name (Pine badge)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_partner1_input")
                )
                OutlinedTextField(
                    value = p2,
                    onValueChange = { p2 = it },
                    enabled = !preferences.isServerConnected,
                    label = { Text("Partner 2 Name (Terracotta badge)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_partner2_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Young Child Helper Mode",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(
                            text = "Show toddler Star Jar helper tab while child is too young for their own login",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = youngChildHelperEnabled,
                        onCheckedChange = { youngChildHelperEnabled = it },
                        modifier = Modifier.testTag("settings_young_child_helper_switch")
                    )
                }

                if (youngChildHelperEnabled) {
                    OutlinedTextField(
                        value = toddler,
                        onValueChange = { toddler = it },
                        label = { Text("Young Child Helper Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = reward,
                        onValueChange = { reward = it },
                        label = { Text("Weekly Helper Reward") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Column {
                        Text(
                            text = "Weekly Star Goal: ${starGoal.roundToInt()} stars",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Slider(
                            value = starGoal,
                            onValueChange = { starGoal = it },
                            valueRange = 5f..25f,
                            steps = 19
                        )
                    }
                } else {
                    OutlinedTextField(
                        value = childName,
                        onValueChange = { childName = it },
                        enabled = !preferences.isServerConnected,
                        label = { Text("Child Name (for chore assignments)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_child_name_input")
                    )
                }

                HorizontalDivider()

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.NotificationsActive,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Gentle Scheduled Reminders",
                        style = MaterialTheme.typography.titleSmall
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Enable Gentle Nudges",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(
                            text = "Low-noise notifications on this phone. Always silent after 7:00 PM bedtime.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = remindersEnabled,
                        onCheckedChange = { wantEnable ->
                            if (!wantEnable) {
                                remindersEnabled = false
                                permissionNotice = null
                            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.POST_NOTIFICATIONS
                                ) != PackageManager.PERMISSION_GRANTED
                            ) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                remindersEnabled = true
                                permissionNotice = null
                            }
                        },
                        modifier = Modifier.testTag("settings_reminders_master_switch")
                    )
                }

                if (permissionNotice != null) {
                    Text(
                        text = permissionNotice ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                if (remindersEnabled) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Morning Kickoff (~8:30 AM)", style = MaterialTheme.typography.labelMedium)
                            Text(
                                "Single gentle summary of today's top focus item",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = morningNudgeEnabled,
                            onCheckedChange = { morningNudgeEnabled = it },
                            modifier = Modifier.testTag("settings_morning_nudge_switch")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Evening Launchpad (~6:00 PM)", style = MaterialTheme.typography.labelMedium)
                            Text(
                                "Keys, bags & quiet prep before 7 PM quiet hours",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = eveningLaunchpadNudgeEnabled,
                            onCheckedChange = { eveningLaunchpadNudgeEnabled = it },
                            modifier = Modifier.testTag("settings_evening_nudge_switch")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Critical Safety & System Checks", style = MaterialTheme.typography.labelMedium)
                            Text(
                                "Nudge when furnace, stove, radon, or server checks are due",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = safetyAlertNudgeEnabled,
                            onCheckedChange = { safetyAlertNudgeEnabled = it },
                            modifier = Modifier.testTag("settings_safety_nudge_switch")
                        )
                    }
                }

                HorizontalDivider()

                Text("Craftsman Theme", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = themeMode == mode,
                            onClick = { themeMode = mode },
                            label = { Text(mode.label) }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        p1,
                        p2,
                        childName,
                        toddler,
                        starGoal.roundToInt(),
                        reward,
                        youngChildHelperEnabled,
                        themeMode
                    )
                    onSaveReminders(
                        remindersEnabled,
                        morningNudgeEnabled,
                        eveningLaunchpadNudgeEnabled,
                        safetyAlertNudgeEnabled
                    )
                },
                modifier = Modifier.testTag("save_settings_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun ServerSyncDialog(
    preferences: HouseholdPreferences,
    syncStatus: SyncUiStatus,
    feedbackMessage: String?,
    onDismiss: () -> Unit,
    onConnect: (serverUrl: String, apiKey: String) -> Unit,
    onSyncNow: () -> Unit,
    onDisconnect: () -> Unit
) {
    var serverUrl by remember(preferences.serverUrl) { mutableStateOf(preferences.serverUrl) }
    var apiKey by remember(preferences.userApiKey) { mutableStateOf(preferences.userApiKey) }
    var keyVisible by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Self-Hosted Server Sync",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Connect to your Unraid / Docker sync endpoint (port 3480 via HTTPS subdomain). Works fully offline if internet drops or your server enters Maintenance Mode.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (!preferences.isServerConnected) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = "Linking loads your household's master task catalog from the server and replaces this phone's offline starter data so tasks never duplicate across devices.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp)
                                .testTag("sync_master_replace_notice")
                        )
                    }
                }

                if (preferences.isServerConnected) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "Connected as ${preferences.authenticatedUsername} (${preferences.effectiveRole.label})",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = when (syncStatus) {
                                    is SyncUiStatus.Synced -> "Up to date · Revision #${syncStatus.serverRevision}"
                                    is SyncUiStatus.Syncing -> "Syncing now…"
                                    is SyncUiStatus.MaintenanceOffline -> syncStatus.message
                                    is SyncUiStatus.OfflinePending -> syncStatus.message
                                    is SyncUiStatus.AuthError -> syncStatus.message
                                    SyncUiStatus.LocalOnly -> "Ready to sync"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = serverUrl,
                    onValueChange = { serverUrl = it },
                    label = { Text("Sync Server URL (HTTPS)") },
                    placeholder = { Text("https://hearthstead.yourdomain.com") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sync_server_url_input")
                )

                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = { Text("Personal User Secret Key") },
                    placeholder = { Text("hs_...") },
                    singleLine = true,
                    visualTransformation = if (keyVisible) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { keyVisible = !keyVisible }) {
                            Icon(
                                imageVector = if (keyVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                contentDescription = if (keyVisible) "Hide key" else "Show key"
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sync_api_key_input")
                )

                if (!feedbackMessage.isNullOrBlank()) {
                    Text(
                        text = feedbackMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (syncStatus is SyncUiStatus.AuthError || syncStatus is SyncUiStatus.OfflinePending) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier.testTag("sync_feedback_text")
                    )
                }

                if (preferences.isServerConnected) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onSyncNow,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("sync_now_button")
                        ) {
                            Text("Sync Now")
                        }
                        TextButton(
                            onClick = onDisconnect,
                            modifier = Modifier.testTag("disconnect_server_button")
                        ) {
                            Text("Disconnect")
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConnect(serverUrl, apiKey) },
                enabled = syncStatus !is SyncUiStatus.Syncing,
                modifier = Modifier.testTag("connect_server_button")
            ) {
                Text(if (syncStatus is SyncUiStatus.Syncing) "Connecting…" else "Verify & Connect")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}
