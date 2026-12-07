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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.HomeSystemEntity
import com.example.data.model.HouseFloor
import com.example.data.model.SystemCondition
import com.example.ui.components.EmptyCraftsmanCard
import com.example.ui.components.FloorBadge
import com.example.ui.components.SystemEditorDialog
import com.example.ui.components.systemConditionColors
import com.example.ui.components.systemIconForKey
import com.example.ui.viewmodel.HearthsteadUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SystemsScreen(
    uiState: HearthsteadUiState,
    onSelectSystem: (Long) -> Unit,
    onAddSystem: (
        name: String,
        category: String,
        condition: SystemCondition,
        installEra: String,
        modelOrSpec: String,
        filterOrSupplyNote: String,
        safetyOrWatchNote: String,
        houseFloor: HouseFloor
    ) -> Unit,
    onRefresh: () -> Unit,
    onOpenSupplies: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var selectedFloor by remember { mutableStateOf<HouseFloor?>(null) }
    val agingSystems = remember(uiState.systems) {
        uiState.systems.filter { it.condition == SystemCondition.AGING_WATCH }
    }
    val visibleSystems = remember(uiState.systems, selectedFloor) {
        if (selectedFloor == null) uiState.systems else uiState.systems.filter { it.houseFloor == selectedFloor }
    }

    PullToRefreshBox(
        isRefreshing = uiState.isRefreshing,
        onRefresh = onRefresh,
        modifier = modifier.fillMaxSize()
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("systems_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "systems_header") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "APPLIANCE & HOME SYSTEMS LOGBOOK",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Your Home Systems",
                                style = MaterialTheme.typography.headlineLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        Surface(
                            onClick = onOpenSupplies,
                            shape = RoundedCornerShape(14.dp),
                            color = if (uiState.lowStockCount > 0) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            },
                            border = BorderStroke(
                                1.dp,
                                if (uiState.lowStockCount > 0) {
                                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                }
                            ),
                            modifier = Modifier.testTag("systems_open_restock_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ShoppingCart,
                                    contentDescription = "Open shared restock list",
                                    tint = if (uiState.lowStockCount > 0) {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (uiState.lowStockCount > 0) {
                                        "Restock (${uiState.lowStockCount})"
                                    } else {
                                        "Supplies"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (uiState.lowStockCount > 0) {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }
                    Text(
                        text = "Filter sizes, safety checks, receipts, and service history for your 1980s Aurora home.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (agingSystems.isNotEmpty()) {
                item(key = "aging_watch_callout") {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f)),
                        onClick = { onSelectSystem(agingSystems.first().id) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("aging_watch_callout")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Visibility,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(24.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "On Aging Watch: ${agingSystems.joinToString(", ") { it.name }}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                                Text(
                                    text = "Tap to log coil/seal notes, anti-tip checks, and track repair vs. replace decisions.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }
            }

            item(key = "systems_floor_filter") {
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
                        FilterChip(
                            selected = selectedFloor == floor,
                            onClick = { selectedFloor = floor },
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
                                if (floor == null) "systems_floor_all" else "systems_floor_${floor.name.lowercase()}"
                            )
                        )
                    }
                }
            }

            if (visibleSystems.isEmpty()) {
                item(key = "empty_systems") {
                    EmptyCraftsmanCard(
                        icon = Icons.Filled.Build,
                        title = if (selectedFloor == null) "No home systems logged" else "No systems on ${selectedFloor?.label}",
                        subtitle = "Switch floors or tap Add System to track filter sizes, safety notes, and service history."
                    )
                }
            } else {
                items(
                    items = visibleSystems,
                    key = { it.id }
                ) { system ->
                    val linkedCount = uiState.allTasks.count { it.systemId == system.id }
                    SystemCard(
                        system = system,
                        linkedTaskCount = linkedCount,
                        onClick = { onSelectSystem(system.id) }
                    )
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = { showAddDialog = true },
            icon = {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = stringResource(R.string.cd_add_system)
                )
            },
            text = { Text("Add System") },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_system_fab")
        )
    }

    if (showAddDialog) {
        SystemEditorDialog(
            existing = null,
            onDismiss = { showAddDialog = false },
            onSave = { name, cat, cond, era, model, filter, safety, floor ->
                onAddSystem(name, cat, cond, era, model, filter, safety, floor)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun SystemCard(
    system: HomeSystemEntity,
    linkedTaskCount: Int,
    onClick: () -> Unit
) {
    val (badgeBg, badgeFg) = systemConditionColors(system.condition)

    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (system.condition == SystemCondition.AGING_WATCH) {
                MaterialTheme.colorScheme.tertiary.copy(alpha = 0.6f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("system_card_${system.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = badgeBg,
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = systemIconForKey(system.iconKey),
                        contentDescription = null,
                        tint = badgeFg,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = system.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = badgeBg
                    ) {
                        Text(
                            text = system.condition.badgeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = badgeFg,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FloorBadge(floor = system.houseFloor)
                    Text(
                        text = "${system.category} · ${system.installEra}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (system.filterOrSupplyNote.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = system.filterOrSupplyNote,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (linkedTaskCount > 0) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "$linkedTaskCount linked maintenance reminder${if (linkedTaskCount > 1) "s" else ""}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "Open ${system.name} details",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
