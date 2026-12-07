package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Fireplace
import androidx.compose.material.icons.filled.Garage
import androidx.compose.material.icons.filled.HomeRepairService
import androidx.compose.material.icons.filled.Kitchen
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.LocalDining
import androidx.compose.material.icons.filled.LocalFlorist
import androidx.compose.material.icons.filled.LocalLaundryService
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Park
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.Roofing
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Toys
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.HouseFloor
import com.example.data.model.HouseholdPreferences
import com.example.data.model.HouseholdTaskEntity
import com.example.data.model.PartnerRole
import com.example.data.model.SystemCondition
import com.example.ui.viewmodel.WeeklyWorkloadBalance
import com.example.util.DateUtils

import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.CheckBoxOutlineBlank
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.Construction
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.FilterCenterFocus
import androidx.compose.material.icons.filled.GppBad
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.text.style.TextDecoration
import com.example.data.repository.SyncUiStatus

@Composable
fun partnerAccentColor(role: PartnerRole): Color = when (role) {
    PartnerRole.PARTNER_1 -> MaterialTheme.colorScheme.primary
    PartnerRole.PARTNER_2 -> MaterialTheme.colorScheme.secondary
    PartnerRole.CHILD -> MaterialTheme.colorScheme.tertiary
    PartnerRole.UNASSIGNED -> MaterialTheme.colorScheme.onSurfaceVariant
}

@Composable
fun partnerContainerColor(role: PartnerRole): Color = when (role) {
    PartnerRole.PARTNER_1 -> MaterialTheme.colorScheme.primaryContainer
    PartnerRole.PARTNER_2 -> MaterialTheme.colorScheme.secondaryContainer
    PartnerRole.CHILD -> MaterialTheme.colorScheme.tertiaryContainer
    PartnerRole.UNASSIGNED -> MaterialTheme.colorScheme.surfaceVariant
}

@Composable
fun partnerOnContainerColor(role: PartnerRole): Color = when (role) {
    PartnerRole.PARTNER_1 -> MaterialTheme.colorScheme.onPrimaryContainer
    PartnerRole.PARTNER_2 -> MaterialTheme.colorScheme.onSecondaryContainer
    PartnerRole.CHILD -> MaterialTheme.colorScheme.onTertiaryContainer
    PartnerRole.UNASSIGNED -> MaterialTheme.colorScheme.onSurfaceVariant
}

@Composable
fun systemConditionColors(condition: SystemCondition): Pair<Color, Color> = when (condition) {
    SystemCondition.AGING_WATCH -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
    SystemCondition.REFRESHED -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
    SystemCondition.NEW -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
}

fun systemIconForKey(iconKey: String): ImageVector = when (iconKey) {
    "oven" -> Icons.Filled.LocalDining
    "water_softener", "water", "plumbing" -> Icons.Filled.WaterDrop
    "radon" -> Icons.Filled.Air
    "hvac" -> Icons.Filled.AcUnit
    "water_heater" -> Icons.Filled.Whatshot
    "dishwasher" -> Icons.Filled.LocalLaundryService
    "fridge", "kitchen" -> Icons.Filled.Kitchen
    "trilevel", "basement" -> Icons.Filled.Layers
    "siding", "roof" -> Icons.Filled.Roofing
    "sewer_tree", "sprinkler" -> Icons.Filled.Park
    "garage" -> Icons.Filled.Garage
    "litterbox" -> Icons.Filled.Pets
    "wood_stove" -> Icons.Filled.Fireplace
    "server_room" -> Icons.Filled.Dns
    else -> Icons.Filled.HomeRepairService
}

fun toddlerIconForKey(iconKey: String): ImageVector = when (iconKey) {
    "toys" -> Icons.Filled.Toys
    "laundry" -> Icons.Filled.Checkroom
    "books" -> Icons.Filled.MenuBook
    "socks" -> Icons.Filled.AutoAwesome
    "plants" -> Icons.Filled.LocalFlorist
    "wipe" -> Icons.Filled.CleaningServices
    else -> Icons.Filled.AutoAwesome
}

@Composable
fun PartnerSwitcherBar(
    preferences: HouseholdPreferences,
    syncStatus: SyncUiStatus,
    onSelectPartner: (PartnerRole) -> Unit,
    onOpenSync: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (preferences.isServerConnected) {
            val role = preferences.effectiveRole
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .testTag("connected_identity_badge"),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                onClick = onOpenSync
            ) {
                Row(
                    modifier = Modifier
                        .height(48.dp)
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.VerifiedUser,
                        contentDescription = null,
                        tint = partnerAccentColor(role),
                        modifier = Modifier.size(18.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = preferences.authenticatedUsername.ifBlank { preferences.displayNameFor(role) },
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${role.label} · Synced Key",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        } else {
            Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    PartnerPill(
                        name = preferences.displayNameFor(PartnerRole.PARTNER_1),
                        selected = preferences.activePartner == PartnerRole.PARTNER_1,
                        selectedColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.onPrimary,
                        onClick = { onSelectPartner(PartnerRole.PARTNER_1) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("switch_partner_1")
                    )
                    PartnerPill(
                        name = preferences.displayNameFor(PartnerRole.PARTNER_2),
                        selected = preferences.activePartner == PartnerRole.PARTNER_2,
                        selectedColor = MaterialTheme.colorScheme.secondary,
                        selectedTextColor = MaterialTheme.colorScheme.onSecondary,
                        onClick = { onSelectPartner(PartnerRole.PARTNER_2) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("switch_partner_2")
                    )
                }
            }
        }

        val syncIcon = when (syncStatus) {
            is SyncUiStatus.Synced -> Icons.Filled.CloudDone
            is SyncUiStatus.Syncing -> Icons.Filled.CloudSync
            is SyncUiStatus.MaintenanceOffline -> Icons.Filled.Construction
            is SyncUiStatus.AuthError -> Icons.Filled.GppBad
            is SyncUiStatus.OfflinePending -> Icons.Filled.CloudOff
            SyncUiStatus.LocalOnly -> Icons.Filled.CloudSync
        }
        val syncTint = when (syncStatus) {
            is SyncUiStatus.Synced -> MaterialTheme.colorScheme.primary
            is SyncUiStatus.AuthError -> MaterialTheme.colorScheme.error
            is SyncUiStatus.MaintenanceOffline, is SyncUiStatus.OfflinePending -> MaterialTheme.colorScheme.tertiary
            else -> MaterialTheme.colorScheme.onSurface
        }

        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            IconButton(
                onClick = onOpenSync,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("open_sync_button")
            ) {
                Icon(
                    imageVector = syncIcon,
                    contentDescription = "Server Sync",
                    tint = syncTint
                )
            }
        }

        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("open_settings_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = stringResource(R.string.cd_settings),
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
fun SyncStatusBanner(
    syncStatus: SyncUiStatus,
    isServerConnected: Boolean,
    onOpenSync: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (bg, fg, icon, text) = when (syncStatus) {
        SyncUiStatus.LocalOnly -> if (!isServerConnected) {
            return
        } else {
            Quad(
                MaterialTheme.colorScheme.surfaceVariant,
                MaterialTheme.colorScheme.onSurfaceVariant,
                Icons.Filled.CloudSync,
                "Connecting to Hearthstead server…"
            )
        }
        SyncUiStatus.Syncing -> Quad(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
            Icons.Filled.CloudSync,
            "Syncing household ledger with server…"
        )
        is SyncUiStatus.Synced -> Quad(
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
            MaterialTheme.colorScheme.onPrimaryContainer,
            Icons.Filled.CloudDone,
            "Synced with self-hosted server · Rev #${syncStatus.serverRevision} · Pull down to refresh"
        )
        is SyncUiStatus.MaintenanceOffline -> Quad(
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer,
            Icons.Filled.Construction,
            syncStatus.message
        )
        is SyncUiStatus.OfflinePending -> Quad(
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer,
            Icons.Filled.CloudOff,
            syncStatus.message
        )
        is SyncUiStatus.AuthError -> Quad(
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
            Icons.Filled.GppBad,
            syncStatus.message
        )
    }

    Surface(
        onClick = onOpenSync,
        shape = MaterialTheme.shapes.medium,
        color = bg,
        border = BorderStroke(1.dp, fg.copy(alpha = 0.25f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("sync_status_banner")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = fg,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
fun FloorBadge(
    floor: HouseFloor,
    modifier: Modifier = Modifier
) {
    if (floor == HouseFloor.WHOLE_HOME) return
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Layers,
                contentDescription = "House level: ${floor.label}",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(11.dp)
            )
            Text(
                text = floor.shortLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun EveningQuietHoursBanner(
    hiddenCount: Int,
    isBypassed: Boolean,
    onToggleBypass: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("evening_quiet_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Bedtime,
                contentDescription = "After-7 PM Quiet Mode",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "After-7 PM Quiet Mode",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Text(
                    text = if (isBypassed) {
                        "Showing all tasks including loud & Top Floor chores."
                    } else {
                        "Hiding $hiddenCount loud or Top Floor task${if (hiddenCount == 1) "" else "s"} while little ones sleep."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                )
            }
            TextButton(
                onClick = onToggleBypass,
                modifier = Modifier.testTag("toggle_evening_quiet_button")
            ) {
                Text(if (isBypassed) "Quiet Only" else "Show All")
            }
        }
    }
}

@Composable
fun LowBatteryBanner(
    onDisable: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.35f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("low_battery_banner")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.BatterySaver,
                contentDescription = "Low-Battery Day mode",
                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Low-Battery Day Mode",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
                Text(
                    text = "Showing bare-minimum essentials only. Everything else can wait.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f)
                )
            }
            TextButton(
                onClick = onDisable,
                modifier = Modifier.testTag("disable_low_battery_button")
            ) {
                Text("Show All")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun FocusSpotlightCard(
    task: HouseholdTaskEntity,
    preferences: HouseholdPreferences,
    todayEpochDay: Long,
    systemName: String?,
    canShuffle: Boolean,
    onComplete: () -> Unit,
    onPickAnother: () -> Unit,
    onSnoozeTomorrow: () -> Unit,
    onRequestHandoff: (() -> Unit)? = null,
    onAcknowledgeHandoff: (() -> Unit)? = null,
    onLongPressEdit: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val microSteps = remember(task.microSteps) { task.parsedMicroSteps() }
    var checkedSteps by remember(task.id, task.microSteps) { mutableStateOf(emptySet<Int>()) }
    val isDueOrOverdue = task.nextDueEpochDay <= todayEpochDay
    val haptics = LocalHapticFeedback.current
    val cardShape = MaterialTheme.shapes.large

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .then(
                if (onLongPressEdit != null) {
                    Modifier.combinedClickable(
                        onClick = {},
                        onLongClickLabel = "Edit task",
                        onLongClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onLongPressEdit()
                        }
                    )
                } else {
                    Modifier
                }
            )
            .testTag("focus_spotlight_card"),
        shape = cardShape,
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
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
                        imageVector = Icons.Filled.FilterCenterFocus,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "FOCUS SPOTLIGHT · DO JUST ONE",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                EffortBadge(points = task.effortPoints)
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = systemName ?: task.category.displayName,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FloorBadge(floor = task.houseFloor)
                Text(
                    text = "· ${DateUtils.formatDueLabel(task.nextDueEpochDay, todayEpochDay)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "· ${preferences.displayNameFor(task.assignee)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = task.title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (task.description.isNotBlank()) {
                Text(
                    text = task.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (task.hasActiveHandoff) {
                TaskHandoffStrip(
                    task = task,
                    preferences = preferences,
                    onAcknowledge = onAcknowledgeHandoff
                )
            }

            if (microSteps.isNotEmpty()) {
                MicroStepChecklistSection(
                    taskId = task.id,
                    steps = microSteps,
                    checkedIndices = checkedSteps,
                    onToggleStep = { idx ->
                        checkedSteps = if (idx in checkedSteps) checkedSteps - idx else checkedSteps + idx
                    }
                )
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Button(
                    onClick = onComplete,
                    modifier = Modifier.testTag("spotlight_complete_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Mark Done")
                }

                if (canShuffle) {
                    OutlinedButton(
                        onClick = onPickAnother,
                        modifier = Modifier.testTag("pick_for_me_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Shuffle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Pick For Me")
                    }
                }

                if (onRequestHandoff != null) {
                    TextButton(
                        onClick = onRequestHandoff,
                        modifier = Modifier.testTag("spotlight_handoff_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Handshake,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Hand Off")
                    }
                }

                if (isDueOrOverdue) {
                    TextButton(
                        onClick = onSnoozeTomorrow,
                        modifier = Modifier.testTag("spotlight_snooze_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Snooze,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Tomorrow")
                    }
                }
            }
        }
    }
}

@Composable
private fun TaskHandoffStrip(
    task: HouseholdTaskEntity,
    preferences: HouseholdPreferences,
    onAcknowledge: (() -> Unit)?
) {
    val fromName = task.handoffFrom?.let { preferences.displayNameFor(it) } ?: "Partner"
    val toName = task.handoffTo?.let { preferences.displayNameFor(it) }
    val headline = if (toName != null) {
        "Handed off by $fromName → $toName"
    } else {
        "Handed off by $fromName"
    }
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("handoff_banner_${task.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Filled.Handshake,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(16.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = headline,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                if (task.handoffNote.isNotBlank()) {
                    Text(
                        text = "\"${task.handoffNote}\"",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.9f)
                    )
                }
            }
            if (onAcknowledge != null) {
                TextButton(
                    onClick = onAcknowledge,
                    modifier = Modifier.testTag("ack_handoff_${task.id}")
                ) {
                    Text("Got It")
                }
            }
        }
    }
}

@Composable
private fun MicroStepChecklistSection(
    taskId: Long,
    steps: List<String>,
    checkedIndices: Set<Int>,
    onToggleStep: (Int) -> Unit
) {
    val allChecked = steps.isNotEmpty() && checkedIndices.size == steps.size
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(
            width = 1.dp,
            color = if (allChecked) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            steps.forEachIndexed { index, stepText ->
                val isChecked = index in checkedIndices
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onToggleStep(index) }
                        .padding(horizontal = 4.dp, vertical = 6.dp)
                        .testTag("micro_step_${taskId}_$index"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (isChecked) Icons.Filled.CheckBox else Icons.Filled.CheckBoxOutlineBlank,
                        contentDescription = if (isChecked) "Step completed" else "Mark step done",
                        tint = if (isChecked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = stepText,
                        style = MaterialTheme.typography.bodyMedium,
                        textDecoration = if (isChecked) TextDecoration.LineThrough else TextDecoration.None,
                        color = if (isChecked) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            if (allChecked) {
                Text(
                    text = "All steps checked — tap the circle to finish!",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun PartnerPill(
    name: String,
    selected: Boolean,
    selectedColor: Color,
    selectedTextColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bg by animateColorAsState(
        targetValue = if (selected) selectedColor else Color.Transparent,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "partner_pill_bg"
    )
    val fg by animateColorAsState(
        targetValue = if (selected) selectedTextColor else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "partner_pill_fg"
    )

    Row(
        modifier = modifier
            .height(40.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Filled.Person,
            contentDescription = null,
            tint = fg,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = name,
            style = MaterialTheme.typography.labelLarge,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun WeeklyBalanceCard(
    balance: WeeklyWorkloadBalance,
    preferences: HouseholdPreferences,
    onOpenWeeklyWins: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val animatedShare by animateFloatAsState(
        targetValue = balance.partner1Share.coerceIn(0.08f, 0.92f),
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessLow),
        label = "balance_bar_share"
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("weekly_balance_card"),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "WEEKLY WORKLOAD BALANCE",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = balance.statusHeadline,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (balance.isBalanced) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.tertiaryContainer
                    }
                ) {
                    Text(
                        text = if (balance.isBalanced) "In Sync" else "Rebalance",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (balance.isBalanced) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onTertiaryContainer
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            // Dual-color craftsman balance bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(animatedShare)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.primary)
                )
                Box(
                    modifier = Modifier
                        .weight(1f - animatedShare)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.secondary)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                PartnerPointsLegend(
                    name = preferences.displayNameFor(PartnerRole.PARTNER_1),
                    donePts = balance.partner1CompletedPts,
                    assignedPts = balance.partner1AssignedUpcomingPts,
                    dotColor = MaterialTheme.colorScheme.primary,
                    alignment = Alignment.Start
                )
                PartnerPointsLegend(
                    name = preferences.displayNameFor(PartnerRole.PARTNER_2),
                    donePts = balance.partner2CompletedPts,
                    assignedPts = balance.partner2AssignedUpcomingPts,
                    dotColor = MaterialTheme.colorScheme.secondary,
                    alignment = Alignment.End
                )
            }

            if (balance.coachingHint.isNotBlank()) {
                Text(
                    text = balance.coachingHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (onOpenWeeklyWins != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onOpenWeeklyWins,
                        modifier = Modifier.testTag("open_weekly_wins_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.EmojiEvents,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Weekly Wins & History")
                    }
                }
            }
        }
    }
}

@Composable
private fun PartnerPointsLegend(
    name: String,
    donePts: Int,
    assignedPts: Int,
    dotColor: Color,
    alignment: Alignment.Horizontal
) {
    Column(horizontalAlignment = alignment) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = name,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        Text(
            text = "$donePts done · $assignedPts upcoming pts",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
fun TaskCard(
    task: HouseholdTaskEntity,
    preferences: HouseholdPreferences,
    todayEpochDay: Long,
    systemName: String?,
    onComplete: () -> Unit,
    onCycleAssignee: () -> Unit,
    onDelete: (() -> Unit)? = null,
    onSnoozeTomorrow: (() -> Unit)? = null,
    onRequestHandoff: (() -> Unit)? = null,
    onAcknowledgeHandoff: (() -> Unit)? = null,
    onLongPressEdit: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var tipExpanded by remember(task.id) { mutableStateOf(false) }
    val microSteps = remember(task.microSteps) { task.parsedMicroSteps() }
    var stepsExpanded by remember(task.id) { mutableStateOf(false) }
    var checkedSteps by remember(task.id, task.microSteps) { mutableStateOf(emptySet<Int>()) }
    val isOverdue = task.nextDueEpochDay < todayEpochDay
    val isDueToday = task.nextDueEpochDay == todayEpochDay
    val dueText = DateUtils.formatDueLabel(task.nextDueEpochDay, todayEpochDay)
    val haptics = LocalHapticFeedback.current
    val cardShape = MaterialTheme.shapes.medium

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(cardShape)
            .then(
                if (onLongPressEdit != null) {
                    Modifier.combinedClickable(
                        onClick = {},
                        onLongClickLabel = "Edit task",
                        onLongClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onLongPressEdit()
                        }
                    )
                } else {
                    Modifier
                }
            )
            .testTag("task_card_${task.id}"),
        shape = cardShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = 1.dp,
            color = if (isOverdue) {
                MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 48dp accessible completion target
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onComplete)
                        .testTag("complete_task_${task.id}"),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .border(
                                width = 2.dp,
                                color = if (isOverdue) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary,
                                shape = CircleShape
                            )
                            .background(MaterialTheme.colorScheme.surfaceContainerLow),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Check,
                            contentDescription = stringResource(R.string.cd_toggle_complete),
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.45f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = systemName ?: task.category.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            FloorBadge(floor = task.houseFloor)
                            if (task.isTemporary) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    modifier = Modifier.testTag("temp_task_badge_${task.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Schedule,
                                            contentDescription = "Temporary one-off task",
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.size(11.dp)
                                        )
                                        Text(
                                            text = "Temp",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
                                        )
                                    }
                                }
                            }
                            if (task.isQuietAfterBedtime) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Bedtime,
                                            contentDescription = "Quiet after bedtime",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(11.dp)
                                        )
                                        Text(
                                            text = "Quiet",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                            if (task.alternatesPartners) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.tertiaryContainer
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Autorenew,
                                            contentDescription = "Alternates partners each cycle",
                                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                            modifier = Modifier.size(11.dp)
                                        )
                                        Text(
                                            text = "Alternates",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onTertiaryContainer
                                        )
                                    }
                                }
                            }
                            if (task.isSurvivalEssential) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.BatterySaver,
                                            contentDescription = "Low-Battery survival essential",
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(11.dp)
                                        )
                                        Text(
                                            text = "Essential",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        EffortBadge(points = task.effortPoints)
                    }

                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    if (task.description.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = task.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (task.hasActiveHandoff) {
                TaskHandoffStrip(
                    task = task,
                    preferences = preferences,
                    onAcknowledge = onAcknowledgeHandoff
                )
            }

            // Bottom action strip: due date pill + partner reassign chip + micro-steps + Tomorrow snooze + handoff + tip + delete
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = when {
                            isOverdue -> MaterialTheme.colorScheme.secondaryContainer
                            isDueToday -> MaterialTheme.colorScheme.tertiaryContainer
                            else -> MaterialTheme.colorScheme.surfaceVariant
                        }
                    ) {
                        Text(
                            text = dueText,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = when {
                                isOverdue -> MaterialTheme.colorScheme.onSecondaryContainer
                                isDueToday -> MaterialTheme.colorScheme.onTertiaryContainer
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = partnerContainerColor(task.assignee),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onCycleAssignee)
                            .testTag("reassign_task_${task.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SwapHoriz,
                                contentDescription = stringResource(R.string.cd_reassign_task),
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

                    if (microSteps.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (stepsExpanded) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { stepsExpanded = !stepsExpanded }
                                .testTag("micro_steps_toggle_${task.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Checklist,
                                    contentDescription = "Toggle micro-step checklist",
                                    tint = if (stepsExpanded) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Steps ${checkedSteps.size}/${microSteps.size}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (stepsExpanded) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                )
                            }
                        }
                    }

                    if (onRequestHandoff != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onRequestHandoff)
                                .testTag("handoff_task_${task.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Handshake,
                                    contentDescription = "Hand off task to partner",
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Hand Off",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if ((isOverdue || isDueToday) && onSnoozeTomorrow != null) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                            border = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onSnoozeTomorrow)
                                .testTag("snooze_task_${task.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Snooze,
                                    contentDescription = "Push task to tomorrow",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "Tomorrow",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (task.auroraTip.isNotBlank()) {
                        IconButton(
                            onClick = { tipExpanded = !tipExpanded },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                imageVector = if (tipExpanded) Icons.Filled.ExpandLess else Icons.Filled.Lightbulb,
                                contentDescription = "Toggle Aurora home tip",
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    if (onDelete != null) {
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("delete_task_${task.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = stringResource(R.string.cd_delete_task),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = stepsExpanded && microSteps.isNotEmpty()) {
                MicroStepChecklistSection(
                    taskId = task.id,
                    steps = microSteps,
                    checkedIndices = checkedSteps,
                    onToggleStep = { idx ->
                        checkedSteps = if (idx in checkedSteps) checkedSteps - idx else checkedSteps + idx
                    }
                )
            }

            AnimatedVisibility(visible = tipExpanded && task.auroraTip.isNotBlank()) {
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
        }
    }
}

@Composable
fun EffortBadge(points: Int) {
    val label = when (points) {
        1 -> "Quick · 1pt"
        2 -> "Medium · 2pt"
        else -> "Heavy · 3pt"
    }
    Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
fun EmptyCraftsmanCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
