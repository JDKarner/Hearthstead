package com.example.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.HomeSystemEntity
import com.example.data.model.HouseholdPreferences
import com.example.data.model.HouseholdTaskEntity
import com.example.data.model.SupplyCategory
import com.example.util.ReceiptImageUtils

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HandoffTaskDialog(
    task: HouseholdTaskEntity,
    preferences: HouseholdPreferences,
    onDismiss: () -> Unit,
    onConfirm: (note: String) -> Unit
) {
    val recipient = preferences.otherPartnerOf(preferences.effectiveRole)
    val recipientName = preferences.displayNameFor(recipient)
    var note by remember { mutableStateOf("") }
    val quickReasons = listOf(
        "Brain is fried",
        "Kid duty",
        "Out running errands",
        "Low battery"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Filled.Handshake,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary
            )
        },
        title = {
            Text(
                text = "Tap $recipientName In",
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
                Text(
                    text = "Hand off \"${task.title}\" to $recipientName with a quick guilt-free note.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text(
                    text = "Quick reasons",
                    style = MaterialTheme.typography.labelLarge
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    quickReasons.forEach { reason ->
                        FilterChip(
                            selected = note == reason,
                            onClick = { note = reason },
                            label = { Text(reason) },
                            modifier = Modifier.testTag("handoff_reason_${reason.lowercase().replace(" ", "_")}")
                        )
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(160) },
                    label = { Text("Note for $recipientName (optional)") },
                    placeholder = { Text("e.g., Could you grab this after bedtime?") },
                    maxLines = 2,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("handoff_note_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(note.trim()) },
                modifier = Modifier.testTag("confirm_handoff_button")
            ) {
                Text("Hand Off")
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
fun AddSupplyDialog(
    systems: List<HomeSystemEntity>,
    initialSystemId: Long? = null,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        category: SupplyCategory,
        specOrSize: String,
        quantityNote: String,
        systemId: Long?,
        needsRestock: Boolean
    ) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var category by remember {
        mutableStateOf(if (initialSystemId != null) SupplyCategory.HOME_SYSTEM else SupplyCategory.CLEANING)
    }
    var specOrSize by remember { mutableStateOf("") }
    var quantityNote by remember { mutableStateOf("") }
    var selectedSystemId by remember { mutableStateOf(initialSystemId) }
    var needsRestock by remember { mutableStateOf(true) }
    var showError by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Add Household Supply",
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
                    label = { Text("Supply or part name *") },
                    placeholder = { Text("e.g., MERV-11 Furnace Filter 16x25x1") },
                    isError = showError,
                    supportingText = if (showError) {
                        { Text("Please enter an item name") }
                    } else null,
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("supply_name_input")
                )

                Text("Category", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    SupplyCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label) }
                        )
                    }
                }

                OutlinedTextField(
                    value = specOrSize,
                    onValueChange = { specOrSize = it },
                    label = { Text("Exact size, model, or brand (optional)") },
                    placeholder = { Text("e.g., 16x25x1 MERV-11 or 40 lb pellets") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("supply_spec_input")
                )

                OutlinedTextField(
                    value = quantityNote,
                    onValueChange = { quantityNote = it },
                    label = { Text("Target quantity / note (optional)") },
                    placeholder = { Text("e.g., Buy 2 bags or 1 box") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (systems.isNotEmpty()) {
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Add to Need to Buy now",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(
                            text = "Turn off to save as a stocked reference item",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = needsRestock,
                        onCheckedChange = { needsRestock = it },
                        modifier = Modifier.testTag("supply_needs_restock_switch")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isBlank()) {
                        showError = true
                    } else {
                        onSave(name, category, specOrSize, quantityNote, selectedSystemId, needsRestock)
                    }
                },
                modifier = Modifier.testTag("confirm_add_supply_button")
            ) {
                Text("Save Supply")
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
fun ReceiptLightboxDialog(
    title: String,
    receiptPhotoBase64: String,
    onDismiss: () -> Unit
) {
    val bitmap = remember(receiptPhotoBase64) {
        ReceiptImageUtils.decodeReceiptBitmap(receiptPhotoBase64)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .testTag("receipt_lightbox_dialog")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close receipt preview"
                        )
                    }
                }
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = "Receipt photo for $title",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 220.dp, max = 520.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Receipt preview unavailable.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(modifier = Modifier.size(2.dp))
            }
        }
    }
}
