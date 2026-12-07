package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.ColoradoSeason
import com.example.data.model.HomeSystemEntity
import com.example.data.model.HouseFloor
import com.example.data.model.HouseholdTaskEntity
import com.example.data.model.PartnerRole
import com.example.data.model.ServiceLogEntity
import com.example.data.model.SystemCondition
import com.example.data.model.TaskCategory
import com.example.data.model.TaskCompletionEventEntity
import com.example.data.model.ToddlerChoreEntity

class HearthsteadConverters {
    @TypeConverter
    fun fromPartnerRole(value: PartnerRole): String = value.name

    @TypeConverter
    fun toPartnerRole(value: String): PartnerRole =
        runCatching { PartnerRole.valueOf(value) }.getOrDefault(PartnerRole.UNASSIGNED)

    @TypeConverter
    fun fromTaskCategory(value: TaskCategory): String = value.name

    @TypeConverter
    fun toTaskCategory(value: String): TaskCategory =
        runCatching { TaskCategory.valueOf(value) }.getOrDefault(TaskCategory.WEEKLY_CHORE)

    @TypeConverter
    fun fromColoradoSeason(value: ColoradoSeason?): String? = value?.name

    @TypeConverter
    fun toColoradoSeason(value: String?): ColoradoSeason? =
        value?.let { runCatching { ColoradoSeason.valueOf(it) }.getOrNull() }

    @TypeConverter
    fun fromSystemCondition(value: SystemCondition): String = value.name

    @TypeConverter
    fun toSystemCondition(value: String): SystemCondition =
        runCatching { SystemCondition.valueOf(value) }.getOrDefault(SystemCondition.REFRESHED)

    @TypeConverter
    fun fromHouseFloor(value: HouseFloor): String = value.name

    @TypeConverter
    fun toHouseFloor(value: String): HouseFloor =
        runCatching { HouseFloor.valueOf(value) }.getOrDefault(HouseFloor.WHOLE_HOME)
}

@Database(
    entities = [
        HomeSystemEntity::class,
        HouseholdTaskEntity::class,
        ServiceLogEntity::class,
        ToddlerChoreEntity::class,
        TaskCompletionEventEntity::class
    ],
    version = 7,
    exportSchema = false
)
@TypeConverters(HearthsteadConverters::class)
abstract class HearthsteadDatabase : RoomDatabase() {
    abstract fun householdTaskDao(): HouseholdTaskDao
    abstract fun homeSystemDao(): HomeSystemDao
    abstract fun serviceLogDao(): ServiceLogDao
    abstract fun toddlerChoreDao(): ToddlerChoreDao
    abstract fun taskCompletionDao(): TaskCompletionDao

    companion object {
        @Volatile
        private var INSTANCE: HearthsteadDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE household_tasks ADD COLUMN isQuietAfterBedtime INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE household_tasks ADD COLUMN alternatesPartners INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "ALTER TABLE task_completion_events ADD COLUMN previousAssignee TEXT NOT NULL DEFAULT 'UNASSIGNED'"
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val now = System.currentTimeMillis()
                val tables = listOf(
                    "home_systems" to "sys",
                    "household_tasks" to "task",
                    "service_logs" to "log",
                    "toddler_chores" to "toddler",
                    "task_completion_events" to "evt"
                )
                for ((table, prefix) in tables) {
                    db.execSQL("ALTER TABLE $table ADD COLUMN syncId TEXT NOT NULL DEFAULT ''")
                    db.execSQL("ALTER TABLE $table ADD COLUMN updatedAtMs INTEGER NOT NULL DEFAULT $now")
                    db.execSQL("ALTER TABLE $table ADD COLUMN deletedAtMs INTEGER")
                    db.execSQL("ALTER TABLE $table ADD COLUMN needsSync INTEGER NOT NULL DEFAULT 1")
                    db.execSQL("UPDATE $table SET syncId = '$prefix-' || id WHERE syncId = ''")
                }
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE household_tasks ADD COLUMN isTemporary INTEGER NOT NULL DEFAULT 0"
                )
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE home_systems ADD COLUMN houseFloor TEXT NOT NULL DEFAULT 'WHOLE_HOME'"
                )
                db.execSQL(
                    "ALTER TABLE household_tasks ADD COLUMN houseFloor TEXT NOT NULL DEFAULT 'WHOLE_HOME'"
                )
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE household_tasks ADD COLUMN isSurvivalEssential INTEGER NOT NULL DEFAULT 0"
                )
                db.execSQL(
                    "ALTER TABLE household_tasks ADD COLUMN microSteps TEXT NOT NULL DEFAULT ''"
                )
            }
        }

        fun getInstance(context: Context): HearthsteadDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    HearthsteadDatabase::class.java,
                    "hearthstead_home.db"
                )
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7
                    )
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
