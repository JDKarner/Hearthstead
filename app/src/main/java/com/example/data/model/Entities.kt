package com.example.data.model

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import java.util.UUID

@Entity(tableName = "home_systems")
data class HomeSystemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val category: String,
    val condition: SystemCondition,
    val installEra: String,
    val modelOrSpec: String,
    val filterOrSupplyNote: String,
    val safetyOrWatchNote: String,
    val iconKey: String,
    val houseFloor: HouseFloor = HouseFloor.WHOLE_HOME,
    val syncId: String = UUID.randomUUID().toString(),
    val updatedAtMs: Long = System.currentTimeMillis(),
    val deletedAtMs: Long? = null,
    val needsSync: Boolean = true
)

@Entity(
    tableName = "household_tasks",
    foreignKeys = [
        ForeignKey(
            entity = HomeSystemEntity::class,
            parentColumns = ["id"],
            childColumns = ["systemId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index(value = ["systemId"])]
)
data class HouseholdTaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val description: String = "",
    val category: TaskCategory,
    val season: ColoradoSeason? = null,
    val systemId: Long? = null,
    val assignee: PartnerRole = PartnerRole.UNASSIGNED,
    val effortPoints: Int = 1,
    val cadenceDays: Int = 7,
    val nextDueEpochDay: Long,
    val lastCompletedEpochDay: Long? = null,
    val auroraTip: String = "",
    val isSeasonalDoneThisCycle: Boolean = false,
    val isQuietAfterBedtime: Boolean = false,
    val alternatesPartners: Boolean = false,
    val isTemporary: Boolean = false,
    val houseFloor: HouseFloor = HouseFloor.WHOLE_HOME,
    val isSurvivalEssential: Boolean = false,
    val microSteps: String = "",
    val handoffFrom: PartnerRole? = null,
    val handoffTo: PartnerRole? = null,
    val handoffNote: String = "",
    val handoffAtMs: Long? = null,
    val syncId: String = UUID.randomUUID().toString(),
    val updatedAtMs: Long = System.currentTimeMillis(),
    val deletedAtMs: Long? = null,
    val needsSync: Boolean = true
) {
    fun parsedMicroSteps(): List<String> =
        microSteps.lines().map { it.trim() }.filter { it.isNotEmpty() }

    val hasActiveHandoff: Boolean
        get() = handoffFrom != null && handoffTo != null
}

@Entity(
    tableName = "service_logs",
    foreignKeys = [
        ForeignKey(
            entity = HomeSystemEntity::class,
            parentColumns = ["id"],
            childColumns = ["systemId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index(value = ["systemId"])]
)
data class ServiceLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val systemId: Long,
    val performedEpochDay: Long,
    val performedBy: PartnerRole,
    val summary: String,
    val costCents: Int = 0,
    val notes: String = "",
    val vendorName: String = "",
    val receiptPhotoBase64: String = "",
    val syncId: String = UUID.randomUUID().toString(),
    val updatedAtMs: Long = System.currentTimeMillis(),
    val deletedAtMs: Long? = null,
    val needsSync: Boolean = true
)

@Entity(
    tableName = "supply_items",
    foreignKeys = [
        ForeignKey(
            entity = HomeSystemEntity::class,
            parentColumns = ["id"],
            childColumns = ["systemId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index(value = ["systemId"])]
)
data class SupplyItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val category: SupplyCategory = SupplyCategory.HOME_SYSTEM,
    val specOrSize: String = "",
    val quantityNote: String = "",
    val systemId: Long? = null,
    val needsRestock: Boolean = false,
    val markedLowBy: PartnerRole? = null,
    val syncId: String = UUID.randomUUID().toString(),
    val updatedAtMs: Long = System.currentTimeMillis(),
    val deletedAtMs: Long? = null,
    val needsSync: Boolean = true
)

@Entity(tableName = "toddler_chores")
data class ToddlerChoreEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val encouragement: String,
    val iconKey: String,
    val starsEarnedThisWeek: Int = 0,
    val completedToday: Boolean = false,
    val syncId: String = UUID.randomUUID().toString(),
    val updatedAtMs: Long = System.currentTimeMillis(),
    val deletedAtMs: Long? = null,
    val needsSync: Boolean = true
)

@Entity(tableName = "task_completion_events")
data class TaskCompletionEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val taskId: Long,
    val taskTitle: String,
    val completedBy: PartnerRole,
    val effortPoints: Int,
    val completedEpochDay: Long,
    val previousDueEpochDay: Long,
    val previousLastCompletedEpochDay: Long?,
    val previousSeasonalDone: Boolean,
    val previousAssignee: PartnerRole = PartnerRole.UNASSIGNED,
    val linkedServiceLogId: Long? = null,
    val syncId: String = UUID.randomUUID().toString(),
    val updatedAtMs: Long = System.currentTimeMillis(),
    val deletedAtMs: Long? = null,
    val needsSync: Boolean = true
)
