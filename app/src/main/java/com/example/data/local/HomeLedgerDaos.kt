package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.model.HomeSystemEntity
import com.example.data.model.HouseholdTaskEntity
import com.example.data.model.PartnerRole
import com.example.data.model.ServiceLogEntity
import com.example.data.model.SupplyItemEntity
import com.example.data.model.TaskCompletionEventEntity
import com.example.data.model.ToddlerChoreEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface HouseholdTaskDao {
    @Query("SELECT * FROM household_tasks WHERE deletedAtMs IS NULL ORDER BY nextDueEpochDay ASC, effortPoints DESC")
    fun observeAllTasks(): Flow<List<HouseholdTaskEntity>>

    @Query("SELECT * FROM household_tasks WHERE systemId = :systemId AND deletedAtMs IS NULL ORDER BY nextDueEpochDay ASC")
    fun observeTasksForSystem(systemId: Long): Flow<List<HouseholdTaskEntity>>

    @Query("SELECT * FROM household_tasks WHERE id = :id")
    suspend fun getTaskById(id: Long): HouseholdTaskEntity?

    @Query("SELECT * FROM household_tasks WHERE syncId = :syncId LIMIT 1")
    suspend fun getTaskBySyncId(syncId: String): HouseholdTaskEntity?

    @Query("SELECT * FROM household_tasks WHERE deletedAtMs IS NULL")
    suspend fun getAllTasksOnce(): List<HouseholdTaskEntity>

    @Query("SELECT * FROM household_tasks WHERE needsSync = 1")
    suspend fun getDirtyTasks(): List<HouseholdTaskEntity>

    @Query("SELECT COUNT(*) FROM household_tasks WHERE needsSync = 1")
    suspend fun countDirtyTasks(): Int

    @Query("SELECT COUNT(*) FROM household_tasks WHERE deletedAtMs IS NULL")
    suspend fun countTasks(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: HouseholdTaskEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTasks(tasks: List<HouseholdTaskEntity>)

    @Update
    suspend fun updateTask(task: HouseholdTaskEntity)

    @Query("UPDATE household_tasks SET assignee = :assignee, updatedAtMs = :nowMs, needsSync = 1 WHERE id = :taskId")
    suspend fun updateAssignee(taskId: Long, assignee: PartnerRole, nowMs: Long = System.currentTimeMillis())

    @Query("UPDATE household_tasks SET deletedAtMs = :nowMs, updatedAtMs = :nowMs, needsSync = 1 WHERE id = :taskId")
    suspend fun softDeleteTaskById(taskId: Long, nowMs: Long = System.currentTimeMillis())

    @Query("UPDATE household_tasks SET needsSync = 0 WHERE syncId IN (:syncIds)")
    suspend fun clearDirtyBySyncIds(syncIds: List<String>)

    @Query("UPDATE household_tasks SET needsSync = 1")
    suspend fun markAllDirty()

    @Query("DELETE FROM household_tasks")
    suspend fun clearAll()
}

@Dao
interface HomeSystemDao {
    @Query("SELECT * FROM home_systems WHERE deletedAtMs IS NULL ORDER BY CASE condition WHEN 'AGING_WATCH' THEN 0 WHEN 'REFRESHED' THEN 1 ELSE 2 END, name ASC")
    fun observeAllSystems(): Flow<List<HomeSystemEntity>>

    @Query("SELECT * FROM home_systems WHERE id = :id AND deletedAtMs IS NULL")
    fun observeSystemById(id: Long): Flow<HomeSystemEntity?>

    @Query("SELECT * FROM home_systems WHERE id = :id")
    suspend fun getSystemById(id: Long): HomeSystemEntity?

    @Query("SELECT * FROM home_systems WHERE syncId = :syncId LIMIT 1")
    suspend fun getSystemBySyncId(syncId: String): HomeSystemEntity?

    @Query("SELECT * FROM home_systems WHERE deletedAtMs IS NULL")
    suspend fun getAllSystemsOnce(): List<HomeSystemEntity>

    @Query("SELECT * FROM home_systems")
    suspend fun getAllSystemsIncludingDeleted(): List<HomeSystemEntity>

    @Query("SELECT * FROM home_systems WHERE needsSync = 1")
    suspend fun getDirtySystems(): List<HomeSystemEntity>

    @Query("SELECT COUNT(*) FROM home_systems WHERE needsSync = 1")
    suspend fun countDirtySystems(): Int

    @Query("SELECT COUNT(*) FROM home_systems WHERE deletedAtMs IS NULL")
    suspend fun countSystems(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSystem(system: HomeSystemEntity): Long

    @Update
    suspend fun updateSystem(system: HomeSystemEntity)

    @Query("UPDATE home_systems SET deletedAtMs = :nowMs, updatedAtMs = :nowMs, needsSync = 1 WHERE id = :systemId")
    suspend fun softDeleteSystemById(systemId: Long, nowMs: Long = System.currentTimeMillis())

    @Query("UPDATE home_systems SET needsSync = 0 WHERE syncId IN (:syncIds)")
    suspend fun clearDirtyBySyncIds(syncIds: List<String>)

    @Query("UPDATE home_systems SET needsSync = 1")
    suspend fun markAllDirty()

    @Query("DELETE FROM home_systems")
    suspend fun clearAll()
}

@Dao
interface ServiceLogDao {
    @Query("SELECT * FROM service_logs WHERE systemId = :systemId AND deletedAtMs IS NULL ORDER BY performedEpochDay DESC, id DESC")
    fun observeLogsForSystem(systemId: Long): Flow<List<ServiceLogEntity>>

    @Query("SELECT * FROM service_logs WHERE deletedAtMs IS NULL ORDER BY performedEpochDay DESC, id DESC LIMIT 15")
    fun observeRecentLogs(): Flow<List<ServiceLogEntity>>

    @Query("SELECT * FROM service_logs WHERE performedEpochDay >= :sinceEpochDay AND deletedAtMs IS NULL ORDER BY performedEpochDay DESC, id DESC")
    fun observeLogsSince(sinceEpochDay: Long): Flow<List<ServiceLogEntity>>

    @Query("SELECT * FROM service_logs WHERE id = :logId")
    suspend fun getLogById(logId: Long): ServiceLogEntity?

    @Query("SELECT * FROM service_logs WHERE syncId = :syncId LIMIT 1")
    suspend fun getLogBySyncId(syncId: String): ServiceLogEntity?

    @Query("SELECT * FROM service_logs WHERE needsSync = 1")
    suspend fun getDirtyLogs(): List<ServiceLogEntity>

    @Query("SELECT COUNT(*) FROM service_logs WHERE needsSync = 1")
    suspend fun countDirtyLogs(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: ServiceLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLogs(logs: List<ServiceLogEntity>)

    @Update
    suspend fun updateLog(log: ServiceLogEntity)

    @Query("UPDATE service_logs SET deletedAtMs = :nowMs, updatedAtMs = :nowMs, needsSync = 1 WHERE id = :logId")
    suspend fun softDeleteLogById(logId: Long, nowMs: Long = System.currentTimeMillis())

    @Query("UPDATE service_logs SET needsSync = 0 WHERE syncId IN (:syncIds)")
    suspend fun clearDirtyBySyncIds(syncIds: List<String>)

    @Query("UPDATE service_logs SET needsSync = 1")
    suspend fun markAllDirty()

    @Query("DELETE FROM service_logs")
    suspend fun clearAll()
}

@Dao
interface ToddlerChoreDao {
    @Query("SELECT * FROM toddler_chores WHERE deletedAtMs IS NULL ORDER BY id ASC")
    fun observeAllToddlerChores(): Flow<List<ToddlerChoreEntity>>

    @Query("SELECT * FROM toddler_chores WHERE id = :id")
    suspend fun getById(id: Long): ToddlerChoreEntity?

    @Query("SELECT * FROM toddler_chores WHERE syncId = :syncId LIMIT 1")
    suspend fun getBySyncId(syncId: String): ToddlerChoreEntity?

    @Query("SELECT * FROM toddler_chores WHERE needsSync = 1")
    suspend fun getDirtyToddlerChores(): List<ToddlerChoreEntity>

    @Query("SELECT COUNT(*) FROM toddler_chores WHERE needsSync = 1")
    suspend fun countDirtyToddlerChores(): Int

    @Query("SELECT COUNT(*) FROM toddler_chores WHERE deletedAtMs IS NULL")
    suspend fun countToddlerChores(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertToddlerChore(chore: ToddlerChoreEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertToddlerChores(chores: List<ToddlerChoreEntity>)

    @Update
    suspend fun updateToddlerChore(chore: ToddlerChoreEntity)

    @Query("UPDATE toddler_chores SET completedToday = 0, updatedAtMs = :nowMs, needsSync = 1 WHERE deletedAtMs IS NULL")
    suspend fun resetTodayFlags(nowMs: Long = System.currentTimeMillis())

    @Query("UPDATE toddler_chores SET completedToday = 0, starsEarnedThisWeek = 0, updatedAtMs = :nowMs, needsSync = 1 WHERE deletedAtMs IS NULL")
    suspend fun resetWeeklyStars(nowMs: Long = System.currentTimeMillis())

    @Query("UPDATE toddler_chores SET deletedAtMs = :nowMs, updatedAtMs = :nowMs, needsSync = 1 WHERE id = :id")
    suspend fun softDeleteById(id: Long, nowMs: Long = System.currentTimeMillis())

    @Query("UPDATE toddler_chores SET needsSync = 0 WHERE syncId IN (:syncIds)")
    suspend fun clearDirtyBySyncIds(syncIds: List<String>)

    @Query("UPDATE toddler_chores SET needsSync = 1")
    suspend fun markAllDirty()

    @Query("DELETE FROM toddler_chores")
    suspend fun clearAll()
}

@Dao
interface TaskCompletionDao {
    @Query("SELECT * FROM task_completion_events WHERE completedEpochDay >= :sinceEpochDay AND deletedAtMs IS NULL ORDER BY id DESC")
    fun observeRecentCompletions(sinceEpochDay: Long): Flow<List<TaskCompletionEventEntity>>

    @Query("SELECT * FROM task_completion_events WHERE id = :eventId")
    suspend fun getEventById(eventId: Long): TaskCompletionEventEntity?

    @Query("SELECT * FROM task_completion_events WHERE syncId = :syncId LIMIT 1")
    suspend fun getEventBySyncId(syncId: String): TaskCompletionEventEntity?

    @Query("SELECT * FROM task_completion_events WHERE needsSync = 1")
    suspend fun getDirtyEvents(): List<TaskCompletionEventEntity>

    @Query("SELECT COUNT(*) FROM task_completion_events WHERE needsSync = 1")
    suspend fun countDirtyEvents(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(event: TaskCompletionEventEntity): Long

    @Update
    suspend fun updateEvent(event: TaskCompletionEventEntity)

    @Query("UPDATE task_completion_events SET deletedAtMs = :nowMs, updatedAtMs = :nowMs, needsSync = 1 WHERE id = :eventId")
    suspend fun softDeleteEventById(eventId: Long, nowMs: Long = System.currentTimeMillis())

    @Query("UPDATE task_completion_events SET needsSync = 0 WHERE syncId IN (:syncIds)")
    suspend fun clearDirtyBySyncIds(syncIds: List<String>)

    @Query("UPDATE task_completion_events SET needsSync = 1")
    suspend fun markAllDirty()

    @Query("DELETE FROM task_completion_events")
    suspend fun clearAll()
}

@Dao
interface SupplyItemDao {
    @Query("SELECT * FROM supply_items WHERE deletedAtMs IS NULL ORDER BY needsRestock DESC, category ASC, name ASC")
    fun observeAllSupplies(): Flow<List<SupplyItemEntity>>

    @Query("SELECT * FROM supply_items WHERE systemId = :systemId AND deletedAtMs IS NULL ORDER BY needsRestock DESC, name ASC")
    fun observeSuppliesForSystem(systemId: Long): Flow<List<SupplyItemEntity>>

    @Query("SELECT * FROM supply_items WHERE deletedAtMs IS NULL")
    suspend fun getAllSuppliesOnce(): List<SupplyItemEntity>

    @Query("SELECT * FROM supply_items WHERE id = :id")
    suspend fun getById(id: Long): SupplyItemEntity?

    @Query("SELECT * FROM supply_items WHERE syncId = :syncId LIMIT 1")
    suspend fun getBySyncId(syncId: String): SupplyItemEntity?

    @Query("SELECT * FROM supply_items WHERE needsSync = 1")
    suspend fun getDirtySupplies(): List<SupplyItemEntity>

    @Query("SELECT COUNT(*) FROM supply_items WHERE needsSync = 1")
    suspend fun countDirtySupplies(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSupply(item: SupplyItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSupplies(items: List<SupplyItemEntity>)

    @Update
    suspend fun updateSupply(item: SupplyItemEntity)

    @Query("UPDATE supply_items SET deletedAtMs = :nowMs, updatedAtMs = :nowMs, needsSync = 1 WHERE id = :id")
    suspend fun softDeleteById(id: Long, nowMs: Long = System.currentTimeMillis())

    @Query("UPDATE supply_items SET needsSync = 0 WHERE syncId IN (:syncIds)")
    suspend fun clearDirtyBySyncIds(syncIds: List<String>)

    @Query("UPDATE supply_items SET needsSync = 1")
    suspend fun markAllDirty()

    @Query("DELETE FROM supply_items")
    suspend fun clearAll()
}
