package com.example.data.remote

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class RemoteAuthenticatedUser(
    val id: String,
    val username: String,
    val role: String
)

@JsonClass(generateAdapter = true)
data class RemoteHouseholdDirectory(
    val partner1Name: String,
    val partner2Name: String,
    val childName: String,
    val toddlerName: String,
    val weeklyStarGoal: Int,
    val weeklyRewardTitle: String,
    val youngChildHelperEnabled: Boolean,
    val updatedAtMs: Long,
    val serverRevision: Long
)

@JsonClass(generateAdapter = true)
data class WhoAmIResponse(
    val authenticatedUser: RemoteAuthenticatedUser,
    val household: RemoteHouseholdDirectory,
    val serverRevision: Long,
    val catalogEpoch: Long = 1L,
    val maintenanceMode: Boolean,
    val serverTimeMs: Long
)

@JsonClass(generateAdapter = true)
data class SyncVersionResponse(
    val serverRevision: Long,
    val catalogEpoch: Long = 1L,
    val maintenanceMode: Boolean,
    val serverTimeMs: Long
)

@JsonClass(generateAdapter = true)
data class RemoteHomeSystem(
    val syncId: String,
    val name: String,
    val category: String,
    val condition: String,
    val installEra: String,
    val modelOrSpec: String,
    val filterOrSupplyNote: String,
    val safetyOrWatchNote: String,
    val iconKey: String,
    val houseFloor: String = "WHOLE_HOME",
    val updatedAtMs: Long,
    val deletedAtMs: Long? = null
)

@JsonClass(generateAdapter = true)
data class RemoteHouseholdTask(
    val syncId: String,
    val title: String,
    val description: String,
    val category: String,
    val season: String? = null,
    val systemSyncId: String? = null,
    val assignee: String,
    val effortPoints: Int,
    val cadenceDays: Int,
    val nextDueEpochDay: Long,
    val lastCompletedEpochDay: Long? = null,
    val auroraTip: String,
    val isSeasonalDoneThisCycle: Boolean,
    val isQuietAfterBedtime: Boolean,
    val alternatesPartners: Boolean,
    val isTemporary: Boolean = false,
    val houseFloor: String = "WHOLE_HOME",
    val isSurvivalEssential: Boolean = false,
    val microSteps: String = "",
    val handoffFrom: String? = null,
    val handoffTo: String? = null,
    val handoffNote: String = "",
    val handoffAtMs: Long? = null,
    val updatedAtMs: Long,
    val deletedAtMs: Long? = null
)

@JsonClass(generateAdapter = true)
data class RemoteServiceLog(
    val syncId: String,
    val systemSyncId: String,
    val performedEpochDay: Long,
    val performedBy: String,
    val summary: String,
    val costCents: Int,
    val notes: String,
    val vendorName: String = "",
    val receiptPhotoBase64: String = "",
    val updatedAtMs: Long,
    val deletedAtMs: Long? = null
)

@JsonClass(generateAdapter = true)
data class RemoteSupplyItem(
    val syncId: String,
    val name: String,
    val category: String = "HOME_SYSTEM",
    val specOrSize: String = "",
    val quantityNote: String = "",
    val systemSyncId: String? = null,
    val needsRestock: Boolean = false,
    val markedLowBy: String? = null,
    val updatedAtMs: Long,
    val deletedAtMs: Long? = null
)

@JsonClass(generateAdapter = true)
data class RemoteToddlerChore(
    val syncId: String,
    val title: String,
    val encouragement: String,
    val iconKey: String,
    val starsEarnedThisWeek: Int,
    val completedToday: Boolean,
    val updatedAtMs: Long,
    val deletedAtMs: Long? = null
)

@JsonClass(generateAdapter = true)
data class RemoteCompletionEvent(
    val syncId: String,
    val taskSyncId: String,
    val taskTitle: String,
    val completedBy: String,
    val effortPoints: Int,
    val completedEpochDay: Long,
    val previousDueEpochDay: Long,
    val previousLastCompletedEpochDay: Long? = null,
    val previousSeasonalDone: Boolean,
    val previousAssignee: String,
    val linkedServiceLogSyncId: String? = null,
    val updatedAtMs: Long,
    val deletedAtMs: Long? = null
)

@JsonClass(generateAdapter = true)
data class RemoteSettingsPatch(
    val toddlerName: String,
    val weeklyStarGoal: Int,
    val weeklyRewardTitle: String,
    val youngChildHelperEnabled: Boolean,
    val updatedAtMs: Long
)

@JsonClass(generateAdapter = true)
data class SyncPushPayload(
    val systems: List<RemoteHomeSystem> = emptyList(),
    val tasks: List<RemoteHouseholdTask> = emptyList(),
    val serviceLogs: List<RemoteServiceLog> = emptyList(),
    val toddlerChores: List<RemoteToddlerChore> = emptyList(),
    val completionEvents: List<RemoteCompletionEvent> = emptyList(),
    val supplyItems: List<RemoteSupplyItem> = emptyList(),
    val settings: RemoteSettingsPatch? = null
)

@JsonClass(generateAdapter = true)
data class SyncRequest(
    val lastSyncedRevision: Long,
    val push: SyncPushPayload
)

@JsonClass(generateAdapter = true)
data class SyncPullPayload(
    val systems: List<RemoteHomeSystem> = emptyList(),
    val tasks: List<RemoteHouseholdTask> = emptyList(),
    val serviceLogs: List<RemoteServiceLog> = emptyList(),
    val toddlerChores: List<RemoteToddlerChore> = emptyList(),
    val completionEvents: List<RemoteCompletionEvent> = emptyList(),
    val supplyItems: List<RemoteSupplyItem> = emptyList()
)

@JsonClass(generateAdapter = true)
data class SyncResponse(
    val serverRevision: Long,
    val catalogEpoch: Long = 1L,
    val serverTimeMs: Long,
    val authenticatedUser: RemoteAuthenticatedUser,
    val household: RemoteHouseholdDirectory,
    val pull: SyncPullPayload
)
