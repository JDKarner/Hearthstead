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
import com.example.data.model.SupplyCategory
import com.example.data.model.SupplyItemEntity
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

    @TypeConverter
    fun fromSupplyCategory(value: SupplyCategory): String = value.name

    @TypeConverter
    fun toSupplyCategory(value: String): SupplyCategory =
        runCatching { SupplyCategory.valueOf(value) }.getOrDefault(SupplyCategory.HOME_SYSTEM)
}

@Database(
    entities = [
        HomeSystemEntity::class,
        HouseholdTaskEntity::class,
        ServiceLogEntity::class,
        SupplyItemEntity::class,
        ToddlerChoreEntity::class,
        TaskCompletionEventEntity::class
    ],
    version = 8,
    exportSchema = false
)
@TypeConverters(HearthsteadConverters::class)
abstract class HearthsteadDatabase : RoomDatabase() {
    abstract fun householdTaskDao(): HouseholdTaskDao
    abstract fun homeSystemDao(): HomeSystemDao
    abstract fun serviceLogDao(): ServiceLogDao
    abstract fun supplyItemDao(): SupplyItemDao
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

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE household_tasks ADD COLUMN handoffFrom TEXT")
                db.execSQL("ALTER TABLE household_tasks ADD COLUMN handoffTo TEXT")
                db.execSQL("ALTER TABLE household_tasks ADD COLUMN handoffNote TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE household_tasks ADD COLUMN handoffAtMs INTEGER")
                db.execSQL("ALTER TABLE service_logs ADD COLUMN vendorName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE service_logs ADD COLUMN receiptPhotoBase64 TEXT NOT NULL DEFAULT ''")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `supply_items` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `specOrSize` TEXT NOT NULL,
                        `quantityNote` TEXT NOT NULL,
                        `systemId` INTEGER,
                        `needsRestock` INTEGER NOT NULL,
                        `markedLowBy` TEXT,
                        `syncId` TEXT NOT NULL,
                        `updatedAtMs` INTEGER NOT NULL,
                        `deletedAtMs` INTEGER,
                        `needsSync` INTEGER NOT NULL,
                        FOREIGN KEY(`systemId`) REFERENCES `home_systems`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_supply_items_systemId` ON `supply_items` (`systemId`)")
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
                        MIGRATION_6_7,
                        MIGRATION_7_8
                    )
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
