package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.HomeSystemEntity
import com.example.data.model.HouseholdPreferences
import com.example.data.model.PartnerRole
import com.example.data.model.ServiceLogEntity
import com.example.data.model.TaskCompletionEventEntity
import com.example.ui.components.EmptyCraftsmanCard
import com.example.ui.components.partnerContainerColor
import com.example.ui.components.partnerOnContainerColor
import com.example.util.DateUtils

private sealed interface HistoryTimelineEntry {
    val epochDay: Long
    val actor: PartnerRole
    val sortKey: Long

    data class TaskWin(val event: TaskCompletionEventEntity) : HistoryTimelineEntry {
        override val epochDay: Long = event.completedEpochDay
        override val actor: PartnerRole = event.completedBy
        override val sortKey: Long = event.updatedAtMs
    }

    data class ServiceWin(
        val log: ServiceLogEntity,
        val systemName: String
    ) : HistoryTimelineEntry {
        override val epochDay: Long = log.performedEpochDay
        override val actor: PartnerRole = log.performedBy
        override val sortKey: Long = log.updatedAtMs
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeeklyWinsScreen(
    completions: List<TaskCompletionEventEntity>,
    serviceLogs: List<ServiceLogEntity>,
    systems: List<HomeSystemEntity>,
    toddlerStarsThisWeek: Int,
    preferences: HouseholdPreferences,
    todayEpochDay: Long,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var partnerFilter by remember { mutableStateOf<PartnerRole?>(null) }
    val systemNameById = remember(systems) { systems.associate { it.id to it.name } }

    val weekCutoff = todayEpochDay - 6L
    val weekCompletions = remember(completions, weekCutoff) {
        completions.filter { it.completedEpochDay >= weekCutoff }
    }
    val p1WeekPts = remember(weekCompletions) {
        weekCompletions.filter { it.completedBy == PartnerRole.PARTNER_1 }.sumOf { it.effortPoints }
    }
    val p2WeekPts = remember(weekCompletions) {
        weekCompletions.filter { it.completedBy == PartnerRole.PARTNER_2 }.sumOf { it.effortPoints }
    }
    val totalWeekPts = p1WeekPts + p2WeekPts

    // Combine completions + standalone service logs (deduplicate service logs already linked to a task completion)
    val linkedLogIds = remember(completions) {
        completions.mapNotNull { it.linkedServiceLogId }.toSet()
    }
    val groupedTimeline = remember(completions, serviceLogs, systemNameById, partnerFilter, linkedLogIds) {
        val allEntries = buildList {
            completions.forEach { add(HistoryTimelineEntry.TaskWin(it)) }
            serviceLogs.filter { it.id !in linkedLogIds }.forEach { log ->
                add(HistoryTimelineEntry.ServiceWin(log, systemNameById[log.systemId] ?: "Home System"))
            }
        }.filter { entry ->
            partnerFilter == null || entry.actor == partnerFilter
        }.sortedWith(compareByDescending<HistoryTimelineEntry> { it.epochDay }.thenByDescending { it.sortKey })

        allEntries.groupBy { it.epochDay }.toList()
    }

    Column(modifier = modifier.fillMaxSize()) {
        TopAppBar(
            title = {
                Text(
                    text = "Weekly Wins & History",
                    style = MaterialTheme.typography.titleLarge
                )
            },
            navigationIcon = {
                IconButton(
                    onClick = onNavigateBack,
                    modifier = Modifier.testTag("weekly_wins_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back)
                    )
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.background
            )
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .testTag("weekly_wins_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Celebratory 7-Day Highlights Card
            item(key = "wins_hero_card") {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("weekly_wins_summary_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.EmojiEvents,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = "THIS WEEK'S WINS (LAST 7 DAYS)",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            WinMetricTile(
                                value = "${weekCompletions.size}",
                                label = "Tasks Done",
                                modifier = Modifier.weight(1f)
                            )
                            WinMetricTile(
                                value = "$totalWeekPts pts",
                                label = "Team Effort",
                                modifier = Modifier.weight(1f)
                            )
                            if (preferences.youngChildHelperEnabled) {
                                WinMetricTile(
                                    value = "$toddlerStarsThisWeek ★",
                                    label = preferences.toddlerName,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${preferences.displayNameFor(PartnerRole.PARTNER_1)}: $p1WeekPts pts",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "${preferences.displayNameFor(PartnerRole.PARTNER_2)}: $p2WeekPts pts",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }

            // Partner filter chips
            item(key = "partner_filter_row") {
                val filterOptions = listOf(null, PartnerRole.PARTNER_1, PartnerRole.PARTNER_2)
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(filterOptions) { role ->
                        FilterChip(
                            selected = partnerFilter == role,
                            onClick = { partnerFilter = role },
                            label = {
                                Text(
                                    text = if (role == null) "Everyone (30 days)" else preferences.displayNameFor(role)
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer
                            ),
                            modifier = Modifier.testTag(
                                if (role == null) "wins_filter_all" else "wins_filter_${role.name.lowercase()}"
                            )
                        )
                    }
                }
            }

            if (groupedTimeline.isEmpty()) {
                item(key = "empty_wins") {
                    EmptyCraftsmanCard(
                        icon = Icons.Filled.Star,
                        title = "No completed wins logged yet",
                        subtitle = "Check off any chore or log home maintenance to celebrate your household's momentum here."
                    )
                }
            } else {
                groupedTimeline.forEach { (epochDay, dayEntries) ->
                    item(key = "day_header_$epochDay") {
                        Spacer(modifier = Modifier.height(2.dp))
                        val dayLabel = when (epochDay) {
                            todayEpochDay -> "Today · ${DateUtils.formatShortDate(epochDay)}"
                            todayEpochDay - 1L -> "Yesterday · ${DateUtils.formatShortDate(epochDay)}"
                            else -> DateUtils.formatShortDate(epochDay)
                        }
                        Text(
                            text = dayLabel,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    items(
                        items = dayEntries,
                        key = { entry ->
                            when (entry) {
                                is HistoryTimelineEntry.TaskWin -> "win_task_${entry.event.id}"
                                is HistoryTimelineEntry.ServiceWin -> "win_log_${entry.log.id}"
                            }
                        }
                    ) { entry ->
                        TimelineWinCard(
                            entry = entry,
                            preferences = preferences
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WinMetricTile(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun TimelineWinCard(
    entry: HistoryTimelineEntry,
    preferences: HouseholdPreferences
) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = when (entry) {
                    is HistoryTimelineEntry.TaskWin -> Icons.Filled.CheckCircle
                    is HistoryTimelineEntry.ServiceWin -> Icons.Filled.Build
                },
                contentDescription = null,
                tint = when (entry) {
                    is HistoryTimelineEntry.TaskWin -> MaterialTheme.colorScheme.primary
                    is HistoryTimelineEntry.ServiceWin -> MaterialTheme.colorScheme.tertiary
                },
                modifier = Modifier.size(22.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = when (entry) {
                        is HistoryTimelineEntry.TaskWin -> entry.event.taskTitle
                        is HistoryTimelineEntry.ServiceWin -> "${entry.systemName}: ${entry.log.summary}"
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                val subtitle = when (entry) {
                    is HistoryTimelineEntry.TaskWin -> "+${entry.event.effortPoints} effort pt${if (entry.event.effortPoints == 1) "" else "s"}"
                    is HistoryTimelineEntry.ServiceWin -> {
                        val vendor = entry.log.vendorName.ifBlank { "DIY" }
                        "$vendor · ${DateUtils.formatCurrency(entry.log.costCents)}"
                    }
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = partnerContainerColor(entry.actor)
            ) {
                Text(
                    text = preferences.displayNameFor(entry.actor),
                    style = MaterialTheme.typography.labelSmall,
                    color = partnerOnContainerColor(entry.actor),
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}
