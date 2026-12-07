package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import com.example.data.local.AuroraHomeSeeder
import com.example.data.local.HearthsteadDatabase
import com.example.data.local.HouseholdPreferencesStore
import com.example.data.model.HouseFloor
import com.example.data.model.HouseholdPreferences
import com.example.data.model.PartnerRole
import com.example.data.model.SupplyCategory
import com.example.data.model.SystemCondition
import com.example.data.model.TaskCategory
import com.example.data.remote.HearthsteadSyncClient
import com.example.data.remote.RemoteHomeSystem
import com.example.data.remote.RemoteHouseholdTask
import com.example.data.remote.RemoteServiceLog
import com.example.data.remote.RemoteSupplyItem
import com.example.data.remote.RemoteToddlerChore
import com.example.data.remote.SyncPullPayload
import com.example.data.repository.HomeLedgerRepository
import com.example.reminders.GentleReminderEvaluator
import com.example.ui.viewmodel.HomeLedgerViewModel
import com.example.ui.viewmodel.TaskFilter
import com.example.util.DateUtils
import com.example.widget.HearthsteadWidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: HearthsteadDatabase
    private lateinit var repository: HomeLedgerRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, HearthsteadDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = HomeLedgerRepository(db, HouseholdPreferencesStore(context))
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `read string from context`() {
        val appName = context.getString(R.string.app_name)
        assertEquals("Hearthstead", appName)
    }

    @Test
    fun `seeds 1980s Aurora home systems and handles task completion with undo`() = runTest {
        val today = 20_000L
        AuroraHomeSeeder.seedIfEmpty(db, today)

        val systems = db.homeSystemDao().observeAllSystems().first()
        assertEquals(7, systems.size)
        val oven = systems.firstOrNull { it.name.contains("Oven", ignoreCase = true) }
        assertNotNull(oven)
        assertEquals(SystemCondition.AGING_WATCH, oven?.condition)

        val toddlerChores = db.toddlerChoreDao().observeAllToddlerChores().first()
        assertEquals(6, toddlerChores.size)

        val tasks = db.householdTaskDao().observeAllTasks().first()
        val softenerTask = tasks.first { it.title.contains("water softener", ignoreCase = true) }
        val softenerSystemId = softenerTask.systemId!!
        val logsBefore = db.serviceLogDao().observeLogsForSystem(softenerSystemId).first().size

        val outcome = repository.completeTask(
            taskId = softenerTask.id,
            completedBy = PartnerRole.PARTNER_2,
            optionalNote = "Added two bags of solar salt",
            todayEpochDay = today
        )
        assertNotNull(outcome)

        val updatedTask = db.householdTaskDao().getTaskById(softenerTask.id)!!
        assertEquals(today + softenerTask.cadenceDays, updatedTask.nextDueEpochDay)
        val logsAfter = db.serviceLogDao().observeLogsForSystem(softenerSystemId).first().size
        assertEquals(logsBefore + 1, logsAfter)

        repository.undoCompletion(outcome!!.eventId)
        val restoredTask = db.householdTaskDao().getTaskById(softenerTask.id)!!
        assertEquals(softenerTask.nextDueEpochDay, restoredTask.nextDueEpochDay)
        val logsAfterUndo = db.serviceLogDao().observeLogsForSystem(softenerSystemId).first().size
        assertEquals(logsBefore, logsAfterUndo)
    }

    @Test
    fun `toddler helper chore toggles star earned today`() = runTest {
        AuroraHomeSeeder.seedIfEmpty(db, 20_000L)
        val initialChore = db.toddlerChoreDao().observeAllToddlerChores().first().first()
        val startStars = initialChore.starsEarnedThisWeek

        repository.toggleToddlerChore(initialChore.id)
        val afterTap = db.toddlerChoreDao().getById(initialChore.id)!!
        assertTrue(afterTap.completedToday)
        assertEquals(startStars + 1, afterTap.starsEarnedThisWeek)

        repository.toggleToddlerChore(initialChore.id)
        val afterSecondTap = db.toddlerChoreDao().getById(initialChore.id)!!
        assertEquals(false, afterSecondTap.completedToday)
        assertEquals(startStars, afterSecondTap.starsEarnedThisWeek)
    }

    @Test
    fun `mission viejo pack upgrades existing data non-destructively and idempotently`() = runTest {
        val today = 20_000L
        AuroraHomeSeeder.seedIfEmpty(db, today)

        // Simulate existing user service log prior to Mission Viejo update
        val ovenId = db.homeSystemDao().getAllSystemsOnce().first { it.name.contains("Oven") }.id
        repository.addServiceLog(
            systemId = ovenId,
            performedBy = PartnerRole.PARTNER_2,
            summary = "Checked lower bake coil",
            costCents = 0,
            notes = "Still heating evenly",
            performedEpochDay = today
        )
        val ovenLogsBefore = db.serviceLogDao().observeLogsForSystem(ovenId).first().size

        // Apply Mission Viejo pack twice to prove idempotency
        AuroraHomeSeeder.applyMissionViejoPackIfNeeded(db, today)
        AuroraHomeSeeder.applyMissionViejoPackIfNeeded(db, today)

        val systems = db.homeSystemDao().getAllSystemsOnce()
        assertEquals(10, systems.size)
        val sewerTree = systems.firstOrNull { it.name == "Sewer Lateral & Former Tree Site" }
        assertNotNull(sewerTree)
        assertEquals(SystemCondition.AGING_WATCH, sewerTree?.condition)

        val sewerLogs = db.serviceLogDao().observeLogsForSystem(sewerTree!!.id).first()
        assertEquals(1, sewerLogs.size)
        assertTrue(sewerLogs.first().summary.contains("Golden Rain Tree"))

        // Existing user log preserved untouched
        val ovenLogsAfter = db.serviceLogDao().observeLogsForSystem(ovenId).first().size
        assertEquals(ovenLogsBefore, ovenLogsAfter)

        val tasks = db.householdTaskDao().getAllTasksOnce()
        assertTrue(tasks.any { it.title.contains("vinyl/aluminum siding", ignoreCase = true) })
        assertTrue(tasks.none { it.title == "Inspect south & west window caulk and trim" })
        assertTrue(tasks.any { it.title.contains("Oct 15") && it.auroraTip.contains("Oct 15") })
        assertTrue(tasks.any { it.title.contains("Golden Rain Tree", ignoreCase = true) })
        assertEquals(1, tasks.count { it.title.contains("Golden Rain Tree", ignoreCase = true) })
        assertTrue(tasks.any { it.title.contains("tri-level HVAC registers for summer", ignoreCase = true) })
    }

    @Test
    fun `quiet partner 2 pack tags weekday after-bedtime chores idempotently`() = runTest {
        val today = 20_000L
        AuroraHomeSeeder.seedIfEmpty(db, today)
        AuroraHomeSeeder.applyMissionViejoPackIfNeeded(db, today)

        // Apply twice to confirm idempotency
        AuroraHomeSeeder.applyQuietPartner2PackIfNeeded(db, today)
        AuroraHomeSeeder.applyQuietPartner2PackIfNeeded(db, today)
        AuroraHomeSeeder.applyJoshuaCadyRoutineIfNeeded(db, today)
        AuroraHomeSeeder.applyJoshuaCadyRoutineIfNeeded(db, today)

        val tasks = db.householdTaskDao().getAllTasksOnce()
        val cadyWeekdayChores = tasks.filter {
            it.assignee == PartnerRole.PARTNER_2 && it.cadenceDays <= 7 && it.title != "Toddler bath & bedtime routine"
        }
        assertTrue(cadyWeekdayChores.isNotEmpty())
        assertTrue(cadyWeekdayChores.all { it.isQuietAfterBedtime })
        assertTrue(tasks.any { it.title.contains("Quiet laundry fold", ignoreCase = true) })
        assertTrue(tasks.any { it.title == "Quiet kitchen wipe-down & dishwasher load" && it.assignee == PartnerRole.PARTNER_2 })

        val lunchPrep = tasks.filter { it.title == "Toddler lunch & snack prep" }
        assertEquals(1, lunchPrep.size)
        assertEquals(PartnerRole.PARTNER_1, lunchPrep.first().assignee)
    }

    @Test
    fun `chore division assigns Joshua and Cady cleanly and auto-alternates floors with undo`() = runTest {
        val today = 20_000L
        AuroraHomeSeeder.seedIfEmpty(db, today)
        AuroraHomeSeeder.applyMissionViejoPackIfNeeded(db, today)
        AuroraHomeSeeder.applyQuietPartner2PackIfNeeded(db, today)
        AuroraHomeSeeder.applyJoshuaCadyRoutineIfNeeded(db, today)
        AuroraHomeSeeder.applyJoshuaCadyChoreDivisionIfNeeded(db, today)
        AuroraHomeSeeder.applyJoshuaCadyChoreDivisionIfNeeded(db, today)

        val tasks = db.householdTaskDao().getAllTasksOnce()
        val dinner = tasks.first { it.title == "Cook family dinner & kitchen prep" }
        val groceries = tasks.first { it.title == "Weekly meal plan & grocery run" }
        val bedtime = tasks.first { it.title == "Toddler bath & bedtime routine" }
        val toys = tasks.first { it.title == "Quiet living room toy reset & wipe" }
        val floors = tasks.first { it.title == "Vacuum & mop high-traffic floors" }
        val bathrooms = tasks.first { it.title == "Bathrooms scrub & mirror wipe" }

        assertEquals(PartnerRole.PARTNER_1, dinner.assignee)
        assertEquals(PartnerRole.PARTNER_1, groceries.assignee)
        assertEquals(PartnerRole.PARTNER_1, bedtime.assignee)
        assertEquals(PartnerRole.PARTNER_2, toys.assignee)
        assertTrue(toys.isQuietAfterBedtime)

        assertEquals(PartnerRole.PARTNER_1, floors.assignee)
        assertTrue(floors.alternatesPartners)
        assertEquals(PartnerRole.PARTNER_2, bathrooms.assignee)
        assertTrue(bathrooms.alternatesPartners)

        // Completing floors flips next turn to Cady (PARTNER_2)
        val outcome = repository.completeTask(floors.id, PartnerRole.PARTNER_1, todayEpochDay = today)
        assertNotNull(outcome)
        assertTrue(outcome!!.didAlternate)
        assertEquals(PartnerRole.PARTNER_2, outcome.nextAssignee)
        assertEquals(PartnerRole.PARTNER_2, db.householdTaskDao().getTaskById(floors.id)!!.assignee)

        // Undo restores assignee cleanly back to Joshua (PARTNER_1)
        repository.undoCompletion(outcome.eventId)
        assertEquals(PartnerRole.PARTNER_1, db.householdTaskDao().getTaskById(floors.id)!!.assignee)
    }

    @Test
    fun `offline tombstones, sync delta merge with child role, and HTTPS URL enforcement work cleanly`() = runTest {
        val today = 20_000L
        val taskId = repository.addTask(
            title = "Put away backpack",
            description = "Hang backpack on mudroom hook",
            category = TaskCategory.DAILY_CHORE,
            season = null,
            systemId = null,
            assignee = PartnerRole.CHILD,
            effortPoints = 1,
            cadenceDays = 1,
            todayEpochDay = today
        )
        val created = db.householdTaskDao().getTaskById(taskId)!!
        assertEquals(PartnerRole.CHILD, created.assignee)
        assertTrue(created.needsSync)

        // Soft delete hides from active flow but keeps tombstone dirty for sync
        repository.deleteTask(taskId)
        assertTrue(db.householdTaskDao().observeAllTasks().first().none { it.id == taskId })
        assertTrue(db.householdTaskDao().getDirtyTasks().any { it.syncId == created.syncId && it.deletedAtMs != null })

        // Remote delta merge applies a new Child task from server cleanly
        val remoteNow = System.currentTimeMillis() + 5_000L
        repository.syncEngine.mergePullPayload(
            SyncPullPayload(
                tasks = listOf(
                    RemoteHouseholdTask(
                        syncId = "remote-child-task-1",
                        title = "Feed family pet",
                        description = "Evening scoop before dinner",
                        category = TaskCategory.DAILY_CHORE.name,
                        season = null,
                        systemSyncId = null,
                        assignee = PartnerRole.CHILD.name,
                        effortPoints = 1,
                        cadenceDays = 1,
                        nextDueEpochDay = today,
                        lastCompletedEpochDay = null,
                        auroraTip = "",
                        isSeasonalDoneThisCycle = false,
                        isQuietAfterBedtime = false,
                        alternatesPartners = false,
                        updatedAtMs = remoteNow,
                        deletedAtMs = null
                    )
                )
            )
        )

        val merged = db.householdTaskDao().getTaskBySyncId("remote-child-task-1")
        assertNotNull(merged)
        assertEquals(PartnerRole.CHILD, merged!!.assignee)
        assertFalse(merged.needsSync)

        // External HTTP URLs are rejected; HTTPS external subdomains and localhost dev URLs succeed
        assertTrue(HearthsteadSyncClient.normalizeAndValidateServerUrl("http://hearthstead.example.com").isFailure)
        assertTrue(HearthsteadSyncClient.normalizeAndValidateServerUrl("https://hearthstead.example.com/").isSuccess)
        assertTrue(HearthsteadSyncClient.normalizeAndValidateServerUrl("http://10.0.2.2:3480").isSuccess)
    }

    @Test
    fun `temporary phone task logs effort points, archives on completion, and restores on undo`() = runTest {
        val today = 20_000L
        val tempId = repository.addTask(
            title = "Pick up furnace filters at hardware store",
            description = "Grab two 16x25x1 MERV-11 filters",
            category = TaskCategory.WEEKLY_CHORE,
            season = null,
            systemId = null,
            assignee = PartnerRole.PARTNER_1,
            effortPoints = 2,
            cadenceDays = 7,
            isTemporary = true,
            todayEpochDay = today
        )

        val created = db.householdTaskDao().getTaskById(tempId)!!
        assertTrue(created.isTemporary)
        assertTrue(db.householdTaskDao().observeAllTasks().first().any { it.id == tempId })

        val outcome = repository.completeTask(tempId, PartnerRole.PARTNER_1, todayEpochDay = today)
        assertNotNull(outcome)
        assertTrue(outcome!!.wasTemporaryArchived)

        // Archived from active task list, while completion event persists for Weekly Balance
        assertTrue(db.householdTaskDao().observeAllTasks().first().none { it.id == tempId })
        val completions = db.taskCompletionDao().observeRecentCompletions(today - 6L).first()
        assertTrue(completions.any { it.id == outcome.eventId && it.effortPoints == 2 })

        // Undo restores temporary task back into active list
        repository.undoCompletion(outcome.eventId)
        val restored = db.householdTaskDao().getTaskById(tempId)!!
        assertEquals(null, restored.deletedAtMs)
        assertTrue(db.householdTaskDao().observeAllTasks().first().any { it.id == tempId })
    }

    @Test
    fun `expanded catalog pack adds garage door system, everyday chores, and 1980s safety maintenance idempotently`() = runTest {
        val today = 20_000L
        AuroraHomeSeeder.seedIfEmpty(db, today)
        AuroraHomeSeeder.applyMissionViejoPackIfNeeded(db, today)
        AuroraHomeSeeder.applyQuietPartner2PackIfNeeded(db, today)
        AuroraHomeSeeder.applyJoshuaCadyRoutineIfNeeded(db, today)
        AuroraHomeSeeder.applyJoshuaCadyChoreDivisionIfNeeded(db, today)

        // Apply twice to prove idempotency
        AuroraHomeSeeder.applyExpandedCatalogPackIfNeeded(db, today)
        AuroraHomeSeeder.applyExpandedCatalogPackIfNeeded(db, today)

        val systems = db.homeSystemDao().getAllSystemsOnce()
        val garageSystems = systems.filter { it.name == "Garage Door & Opener" }
        assertEquals(1, garageSystems.size)
        assertEquals("garage", garageSystems.first().iconKey)

        val tasks = db.householdTaskDao().getAllTasksOnce()
        val expectedTitles = listOf(
            "Morning dishwasher unload",
            "Weekly fridge purge & leftovers check",
            "Partner 1 weekend laundry (wash, dry & fold)",
            "Partner 2 weekend laundry (wash, dry & fold)",
            "Bath & hand towel swap",
            "Bed sheet swap & wash",
            "Lawn care: mow, edge & weed",
            "Snow shoveling & driveway/sidewalk de-icing",
            "Test garage door safety sensors & lube rollers",
            "Inspect washer hoses, under-sink valves & AC drain line",
            "Clean bathroom exhaust fans & inspect tub/shower caulk"
        )
        for (title in expectedTitles) {
            assertEquals("Expected exactly 1 task titled '$title'", 1, tasks.count { it.title == title })
        }

        val garageTask = tasks.first { it.title == "Test garage door safety sensors & lube rollers" }
        assertEquals(garageSystems.first().id, garageTask.systemId)
        val snowTask = tasks.first { it.title == "Snow shoveling & driveway/sidewalk de-icing" }
        assertTrue(snowTask.auroraTip.contains("24 hours"))
    }

    @Test
    fun `house layout pack adds litterbox, wood stove, server room, backfills floors, and keeps Open chores open`() = runTest {
        val today = 20_000L
        AuroraHomeSeeder.seedIfEmpty(db, today)
        AuroraHomeSeeder.applyMissionViejoPackIfNeeded(db, today)
        AuroraHomeSeeder.applyQuietPartner2PackIfNeeded(db, today)
        AuroraHomeSeeder.applyJoshuaCadyRoutineIfNeeded(db, today)
        AuroraHomeSeeder.applyJoshuaCadyChoreDivisionIfNeeded(db, today)
        AuroraHomeSeeder.applyExpandedCatalogPackIfNeeded(db, today)

        // Apply twice to prove idempotency
        AuroraHomeSeeder.applyHouseLayoutPackIfNeeded(db, today)
        AuroraHomeSeeder.applyHouseLayoutPackIfNeeded(db, today)

        val systems = db.homeSystemDao().getAllSystemsOnce()
        val litterbox = systems.filter { it.name == "Automatic Litterbox" }
        val woodStove = systems.filter { it.name == "Wood Burning Stove & Chimney" }
        val serverRoom = systems.filter { it.name == "Home Server Rack & 3D Printer Room" }
        assertEquals(1, litterbox.size)
        assertEquals(HouseFloor.SUB_MAIN, litterbox.first().houseFloor)
        assertEquals("litterbox", litterbox.first().iconKey)
        assertEquals(1, woodStove.size)
        assertEquals(HouseFloor.SUB_MAIN, woodStove.first().houseFloor)
        assertEquals(1, serverRoom.size)
        assertEquals(HouseFloor.BASEMENT, serverRoom.first().houseFloor)

        // Verify backfill of pre-existing systems
        assertEquals(HouseFloor.MAIN_FLOOR, systems.first { it.name == "Dishwasher" }.houseFloor)
        assertEquals(HouseFloor.BASEMENT, systems.first { it.name == "Furnace & Central AC" }.houseFloor)
        assertEquals(HouseFloor.EXTERIOR_GARAGE, systems.first { it.name == "Garage Door & Opener" }.houseFloor)

        val tasks = db.householdTaskDao().getAllTasksOnce()
        val emptyLitter = tasks.first { it.title == "Empty automatic litterbox drawer & top off litter" }
        assertEquals(4, emptyLitter.cadenceDays)
        assertEquals(PartnerRole.UNASSIGNED, emptyLitter.assignee)
        assertEquals(HouseFloor.SUB_MAIN, emptyLitter.houseFloor)
        assertTrue(emptyLitter.isQuietAfterBedtime)
        assertEquals(litterbox.first().id, emptyLitter.systemId)

        val deepCleanLitter = tasks.first { it.title == "Deep-clean automatic litterbox globe, sensors & carbon filter" }
        assertEquals(30, deepCleanLitter.cadenceDays)
        assertEquals(PartnerRole.UNASSIGNED, deepCleanLitter.assignee)
        assertEquals(HouseFloor.SUB_MAIN, deepCleanLitter.houseFloor)

        assertEquals(1, tasks.count { it.title == "Empty wood stove ash pan, clean glass & sweep hearth" })
        assertEquals(1, tasks.count { it.title == "Annual chimney sweep, creosote & door gasket inspection" })
        assertEquals(1, tasks.count { it.title == "Clean server/PC dust filters, test UPS & check 3D printer safety" })
        assertEquals(1, tasks.count { it.title == "Main Floor open coat closet, entryway & play-kitchen reset" })
        assertEquals(1, tasks.count { it.title == "Sub-Main desks, craft room tidy & standing shower scrub" })

        // Backfilled pre-existing chore floors
        assertEquals(HouseFloor.TOP_FLOOR, tasks.first { it.title == "Bed sheet swap & wash" }.houseFloor)
        assertEquals(HouseFloor.MAIN_FLOOR, tasks.first { it.title == "Morning dishwasher unload" }.houseFloor)
        assertEquals(HouseFloor.BASEMENT, tasks.first { it.title == "Partner 1 weekend laundry (wash, dry & fold)" }.houseFloor)

        // Completing an Open (UNASSIGNED) 4-day chore credits Partner 2 while keeping assignee Open
        val outcome = repository.completeTask(emptyLitter.id, PartnerRole.PARTNER_2, todayEpochDay = today)
        assertNotNull(outcome)
        val afterComplete = db.householdTaskDao().getTaskById(emptyLitter.id)!!
        assertEquals(PartnerRole.UNASSIGNED, afterComplete.assignee)
        assertEquals(today + 4L, afterComplete.nextDueEpochDay)
        val completions = db.taskCompletionDao().observeRecentCompletions(today - 6L).first()
        assertTrue(completions.any { it.id == outcome!!.eventId && it.completedBy == PartnerRole.PARTNER_2 && it.effortPoints == 1 })

        // Undo restores due date cleanly
        repository.undoCompletion(outcome!!.eventId)
        val restored = db.householdTaskDao().getTaskById(emptyLitter.id)!!
        assertEquals(emptyLitter.nextDueEpochDay, restored.nextDueEpochDay)
        assertEquals(PartnerRole.UNASSIGNED, restored.assignee)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `after-7pm quiet guard hides loud and top floor tasks until bypassed and floor filter narrows list`() = runTest {
        val testDispatcher = UnconfinedTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)
        val viewModelStore = ViewModelStore()
        try {
            val today = DateUtils.todayEpochDay()
            repository.addTask(
                title = "Top floor quiet towel swap",
                description = "",
                category = TaskCategory.WEEKLY_CHORE,
                season = null,
                systemId = null,
                assignee = PartnerRole.PARTNER_2,
                effortPoints = 1,
                cadenceDays = 7,
                isQuietAfterBedtime = true,
                houseFloor = HouseFloor.TOP_FLOOR,
                todayEpochDay = today
            )
            repository.addTask(
                title = "Basement loud laundry",
                description = "",
                category = TaskCategory.WEEKLY_CHORE,
                season = null,
                systemId = null,
                assignee = PartnerRole.PARTNER_1,
                effortPoints = 2,
                cadenceDays = 7,
                isQuietAfterBedtime = false,
                houseFloor = HouseFloor.BASEMENT,
                todayEpochDay = today
            )
            repository.addTask(
                title = "Sub-Main quiet litterbox drawer",
                description = "",
                category = TaskCategory.WEEKLY_CHORE,
                season = null,
                systemId = null,
                assignee = PartnerRole.UNASSIGNED,
                effortPoints = 1,
                cadenceDays = 4,
                isQuietAfterBedtime = true,
                houseFloor = HouseFloor.SUB_MAIN,
                todayEpochDay = today
            )

            val factory = object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return HomeLedgerViewModel(repository, eveningQuietProvider = { true }) as T
                }
            }
            val vm = ViewModelProvider(viewModelStore, factory)[HomeLedgerViewModel::class.java]

            val afterSevenState = vm.uiState.first {
                !it.isLoading && it.allTasks.any { t -> t.title == "Sub-Main quiet litterbox drawer" }
            }
            assertTrue(afterSevenState.isEveningQuietHours)
            assertFalse(afterSevenState.eveningQuietBypassed)
            // Top floor task & loud basement task must be hidden; quiet Sub-Main task remains visible
            assertTrue(afterSevenState.todayTasks.any { it.title == "Sub-Main quiet litterbox drawer" })
            assertTrue(afterSevenState.todayTasks.none { it.title == "Top floor quiet towel swap" })
            assertTrue(afterSevenState.todayTasks.none { it.title == "Basement loud laundry" })
            assertTrue(afterSevenState.hiddenByEveningQuietCount >= 2)

            // Floor filter narrows to SUB_MAIN only
            vm.selectFloor(HouseFloor.SUB_MAIN)
            val subMainState = vm.uiState.first { it.selectedFloor == HouseFloor.SUB_MAIN }
            assertTrue(subMainState.todayTasks.all { it.houseFloor == HouseFloor.SUB_MAIN })

            // Clearing floor filter and toggling Show All reveals Top Floor & loud tasks
            vm.selectFloor(null)
            vm.toggleEveningQuietBypass()
            val bypassedState = vm.uiState.first { it.selectedFloor == null && it.eveningQuietBypassed }
            assertTrue(bypassedState.todayTasks.any { it.title == "Top floor quiet towel swap" })
            assertTrue(bypassedState.todayTasks.any { it.title == "Basement loud laundry" })

            // Quiet chip explicitly excludes Top Floor even when bypass is active
            vm.selectFilter(TaskFilter.QUIET)
            val quietChipState = vm.uiState.first { it.selectedFilter == TaskFilter.QUIET }
            assertTrue(quietChipState.todayTasks.none { it.houseFloor == HouseFloor.TOP_FLOOR })
        } finally {
            viewModelStore.clear()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun `adhd household pack splits 5 big chores, adds 5 blind-spot chores, and backfills survival flags and micro-steps idempotently`() = runTest {
        val today = 20_000L
        AuroraHomeSeeder.seedIfEmpty(db, today)
        AuroraHomeSeeder.applyMissionViejoPackIfNeeded(db, today)
        AuroraHomeSeeder.applyQuietPartner2PackIfNeeded(db, today)
        AuroraHomeSeeder.applyJoshuaCadyRoutineIfNeeded(db, today)
        AuroraHomeSeeder.applyJoshuaCadyChoreDivisionIfNeeded(db, today)
        AuroraHomeSeeder.applyExpandedCatalogPackIfNeeded(db, today)
        AuroraHomeSeeder.applyHouseLayoutPackIfNeeded(db, today)

        // Apply twice to prove idempotency
        AuroraHomeSeeder.applyAdhdHouseholdPackIfNeeded(db, today)
        AuroraHomeSeeder.applyAdhdHouseholdPackIfNeeded(db, today)

        val tasks = db.householdTaskDao().getAllTasksOnce()
        val titles = tasks.map { it.title }

        // Old 5 bundled chores are soft-deleted and absent from active catalog
        val retiredTitles = listOf(
            "Vacuum & mop high-traffic floors",
            "Sub-Main desks, craft room tidy & standing shower scrub",
            "Main Floor open coat closet, entryway & play-kitchen reset",
            "Clean server/PC dust filters, test UPS & check 3D printer safety",
            "Weekly meal plan & grocery run"
        )
        retiredTitles.forEach { retired ->
            assertFalse("Expected bundled task to be retired: $retired", titles.contains(retired))
        }

        // All 10 focused split replacement tasks exist exactly once
        val splitTitles = listOf(
            "Vacuum Main & Sub-Main floors",
            "Quick mop kitchen, dining & entryway",
            "Sub-Main computer desks wipe & clear",
            "Sub-Main standing shower glass & drain scrub",
            "Open front coat closet & shoe rack edit",
            "Play-kitchen & toy box 5-min reset",
            "Clean server & Sub-Main desktop PC dust filters",
            "Test UPS battery & check 3D printer filter/smoke alarm",
            "Pick 5 easy dinners & build grocery list",
            "Weekly grocery pickup or store run"
        )
        splitTitles.forEach { title ->
            assertEquals("Expected split task once: $title", 1, tasks.count { it.title == title })
        }

        // Both server/3D printer split tasks stay linked to the server room system
        val serverSystem = db.homeSystemDao().getAllSystemsOnce().first { it.name == "Home Server Rack & 3D Printer Room" }
        assertEquals(serverSystem.id, tasks.first { it.title == "Clean server & Sub-Main desktop PC dust filters" }.systemId)
        assertEquals(serverSystem.id, tasks.first { it.title == "Test UPS battery & check 3D printer filter/smoke alarm" }.systemId)

        // All 5 new ADHD blind-spot chores exist exactly once (and no wet laundry rescue)
        val newAdhdTitles = listOf(
            "Doom pile & flat-surface basket sweep",
            "Cup, water bottle & car trash roundup",
            "Evening launchpad reset (keys, bags, shoes)",
            "Med refills, supply stock & subscription audit",
            "Craft room & 3D printer unfinished project reset"
        )
        newAdhdTitles.forEach { title ->
            assertEquals("Expected ADHD chore once: $title", 1, tasks.count { it.title == title })
        }
        assertTrue(tasks.none { it.title.contains("wet laundry", ignoreCase = true) })

        // Verify survival essential tagging and micro-steps backfill
        val launchpad = tasks.first { it.title == "Evening launchpad reset (keys, bags, shoes)" }
        assertTrue(launchpad.isSurvivalEssential)
        assertTrue(launchpad.parsedMicroSteps().size >= 3)

        val medsAudit = tasks.first { it.title == "Med refills, supply stock & subscription audit" }
        assertTrue(medsAudit.isSurvivalEssential)
        assertEquals(28, medsAudit.cadenceDays)
        assertTrue(medsAudit.parsedMicroSteps().size >= 3)

        val emptyLitter = tasks.first { it.title == "Empty automatic litterbox drawer & top off litter" }
        assertTrue(emptyLitter.isSurvivalEssential)

        val deepCleanLitter = tasks.first { it.title == "Deep-clean automatic litterbox globe, sensors & carbon filter" }
        assertTrue(deepCleanLitter.parsedMicroSteps().size >= 3)
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun `focus mode, pick for me, low-battery day, and push to tomorrow work cleanly in viewModel`() = runTest {
        val testDispatcher = UnconfinedTestDispatcher(testScheduler)
        Dispatchers.setMain(testDispatcher)
        val viewModelStore = ViewModelStore()
        try {
            repository.ensureSeeded()
            val today = DateUtils.todayEpochDay()
            repository.addTask(
                title = "Overdue survival essential",
                description = "",
                category = TaskCategory.DAILY_CHORE,
                season = null,
                systemId = null,
                assignee = PartnerRole.UNASSIGNED,
                effortPoints = 1,
                cadenceDays = 1,
                isQuietAfterBedtime = true,
                houseFloor = HouseFloor.MAIN_FLOOR,
                isSurvivalEssential = true,
                microSteps = "Step 1\nStep 2",
                todayEpochDay = today - 2L
            )
            repository.addTask(
                title = "Overdue optional wipe",
                description = "",
                category = TaskCategory.WEEKLY_CHORE,
                season = null,
                systemId = null,
                assignee = PartnerRole.UNASSIGNED,
                effortPoints = 1,
                cadenceDays = 7,
                isQuietAfterBedtime = true,
                houseFloor = HouseFloor.SUB_MAIN,
                isSurvivalEssential = false,
                microSteps = "Grab cloth\nWipe surface",
                todayEpochDay = today - 1L
            )
            repository.addTask(
                title = "Due today non-essential reset",
                description = "",
                category = TaskCategory.WEEKLY_CHORE,
                season = null,
                systemId = null,
                assignee = PartnerRole.UNASSIGNED,
                effortPoints = 2,
                cadenceDays = 7,
                isQuietAfterBedtime = true,
                houseFloor = HouseFloor.MAIN_FLOOR,
                isSurvivalEssential = false,
                todayEpochDay = today
            )

            val factory = object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return HomeLedgerViewModel(repository, eveningQuietProvider = { false }) as T
                }
            }
            val vm = ViewModelProvider(viewModelStore, factory)[HomeLedgerViewModel::class.java]

            val loaded = vm.uiState.first {
                !it.isLoading && it.allTasks.any { t -> t.title == "Overdue survival essential" }
            }
            assertTrue(loaded.overdueCount >= 2)
            assertFalse(loaded.focusModeEnabled)
            assertFalse(loaded.lowBatteryModeEnabled)

            // Low-Battery Day filters down to survival essentials only
            vm.toggleLowBatteryMode()
            val lowBatteryState = vm.uiState.first { it.lowBatteryModeEnabled }
            assertTrue(lowBatteryState.todayTasks.isNotEmpty())
            assertTrue(lowBatteryState.todayTasks.all { it.isSurvivalEssential })
            assertTrue(lowBatteryState.todayTasks.none { it.title == "Overdue optional wipe" })
            vm.toggleLowBatteryMode()
            vm.uiState.first { !it.lowBatteryModeEnabled }

            // Focus Mode caps visible items to 1 spotlight + up to 2 up-next tasks, with Pick For Me shuffle
            vm.toggleFocusMode()
            val focusState = vm.uiState.first { it.focusModeEnabled && it.spotlightTask != null }
            val firstSpotlightId = focusState.spotlightTask!!.id
            assertTrue(focusState.todayTasks.size <= 2)
            assertTrue(focusState.todayTasks.none { it.id == firstSpotlightId })

            vm.pickRandomFocusTask()
            val shuffledState = vm.uiState.first {
                val spot = it.spotlightTask
                it.focusModeEnabled && spot != null && spot.id != firstSpotlightId
            }
            assertNotNull(shuffledState.spotlightTask)
            assertTrue(shuffledState.spotlightTask!!.id != firstSpotlightId)

            vm.toggleFocusMode()
            vm.uiState.first { !it.focusModeEnabled }

            // Single-task Push to Tomorrow moves nextDueEpochDay to tomorrow
            val optionalTask = db.householdTaskDao().getAllTasksOnce().first { it.title == "Overdue optional wipe" }
            vm.snoozeTaskToTomorrow(optionalTask)
            val afterSingleSnoozeState = vm.uiState.first { state ->
                state.allTasks.firstOrNull { it.id == optionalTask.id }?.nextDueEpochDay == today + 1L
            }
            assertEquals(today + 1L, afterSingleSnoozeState.allTasks.first { it.id == optionalTask.id }.nextDueEpochDay)
            assertNotNull(vm.statusMessage.value)

            // Bulk Push to Tomorrow clears all remaining overdue tasks cleanly
            vm.snoozeAllOverdueToTomorrow()
            val afterBulkSnooze = vm.uiState.first { it.overdueCount == 0 }
            assertEquals(0, afterBulkSnooze.overdueCount)
            val survivalAfterSnooze = db.householdTaskDao().getAllTasksOnce().first { it.title == "Overdue survival essential" }
            assertEquals(today + 1L, survivalAfterSnooze.nextDueEpochDay)
        } finally {
            viewModelStore.clear()
            Dispatchers.resetMain()
        }
    }

    @Test
    fun `supplies starter pack, partner handoffs, and vendor receipt service logs persist cleanly`() = runTest {
        val today = 20_500L
        AuroraHomeSeeder.seedIfEmpty(db, today)
        AuroraHomeSeeder.applyHouseLayoutPackIfNeeded(db, today)

        // Idempotent supplies seeding
        AuroraHomeSeeder.applySuppliesPackIfNeeded(db)
        AuroraHomeSeeder.applySuppliesPackIfNeeded(db)
        val supplies = db.supplyItemDao().getAllSuppliesOnce()
        assertEquals(12, supplies.size)
        val furnaceSupply = supplies.first { it.name.contains("Furnace air filters") }
        assertNotNull(furnaceSupply.systemId)

        // Toggle supply restock flags low and tracks actor
        repository.toggleSupplyRestock(furnaceSupply.id, PartnerRole.PARTNER_2)
        val flagged = db.supplyItemDao().getById(furnaceSupply.id)!!
        assertTrue(flagged.needsRestock)
        assertEquals(PartnerRole.PARTNER_2, flagged.markedLowBy)

        // Add custom supply
        val customSupplyId = repository.addSupplyItem(
            name = "PLA Filament Spool",
            category = SupplyCategory.WORKSHOP_3D,
            specOrSize = "1.75mm Matte Black",
            quantityNote = "2 spools",
            needsRestock = true,
            markedLowBy = PartnerRole.PARTNER_1
        )
        assertNotNull(db.supplyItemDao().getById(customSupplyId))

        // Service log with vendor + receipt base64
        val systemId = db.homeSystemDao().getAllSystemsOnce().first().id
        val logId = repository.addServiceLog(
            systemId = systemId,
            performedBy = PartnerRole.PARTNER_1,
            summary = "Annual chimney sweep",
            costCents = 22_500,
            notes = "Clean flue",
            vendorName = "Aurora Chimney Pro",
            receiptPhotoBase64 = "ZmFrZV9yZWNlaXB0",
            performedEpochDay = today
        )
        val savedLog = db.serviceLogDao().getLogById(logId)!!
        assertEquals("Aurora Chimney Pro", savedLog.vendorName)
        assertEquals("ZmFrZV9yZWNlaXB0", savedLog.receiptPhotoBase64)

        // Partner handoff -> acknowledge -> complete clears handoff
        val taskId = repository.addTask(
            title = "Evening launchpad reset",
            description = "",
            category = TaskCategory.DAILY_CHORE,
            season = null,
            systemId = null,
            assignee = PartnerRole.PARTNER_1,
            effortPoints = 1,
            cadenceDays = 1,
            isQuietAfterBedtime = true,
            houseFloor = HouseFloor.MAIN_FLOOR,
            todayEpochDay = today
        )
        repository.handOffTask(taskId, PartnerRole.PARTNER_1, PartnerRole.PARTNER_2, "Brain is fried")
        val handedOff = db.householdTaskDao().getTaskById(taskId)!!
        assertTrue(handedOff.hasActiveHandoff)
        assertEquals(PartnerRole.PARTNER_2, handedOff.assignee)
        assertEquals(PartnerRole.PARTNER_1, handedOff.handoffFrom)
        assertEquals("Brain is fried", handedOff.handoffNote)

        repository.acknowledgeHandoff(taskId)
        val acked = db.householdTaskDao().getTaskById(taskId)!!
        assertFalse(acked.hasActiveHandoff)
        assertEquals(PartnerRole.PARTNER_2, acked.assignee)

        repository.handOffTask(taskId, PartnerRole.PARTNER_2, PartnerRole.PARTNER_1, "Kid duty")
        repository.completeTask(taskId, PartnerRole.PARTNER_1, todayEpochDay = today)
        val completed = db.householdTaskDao().getTaskById(taskId)!!
        assertFalse(completed.hasActiveHandoff)
    }

    @Test
    fun `gentle reminder evaluator silences after 7pm and widget selector respects quiet hours`() = runTest {
        val today = 20_500L
        val prefs = HouseholdPreferences(
            remindersEnabled = true,
            morningNudgeEnabled = true,
            eveningLaunchpadNudgeEnabled = true,
            safetyAlertNudgeEnabled = true
        )
        val quietMainTask = com.example.data.model.HouseholdTaskEntity(
            id = 1L,
            title = "Evening launchpad reset (keys, bags, shoes)",
            description = "",
            category = TaskCategory.DAILY_CHORE,
            nextDueEpochDay = today,
            isQuietAfterBedtime = true,
            houseFloor = HouseFloor.MAIN_FLOOR,
            isSurvivalEssential = true
        )
        val topFloorTask = com.example.data.model.HouseholdTaskEntity(
            id = 2L,
            title = "Top floor vacuum",
            description = "",
            category = TaskCategory.WEEKLY_CHORE,
            nextDueEpochDay = today - 1L,
            isQuietAfterBedtime = false,
            houseFloor = HouseFloor.TOP_FLOOR
        )
        val safetySystemTask = com.example.data.model.HouseholdTaskEntity(
            id = 3L,
            title = "Replace MERV-11 furnace filter",
            description = "",
            category = TaskCategory.SYSTEM_MAINTENANCE,
            nextDueEpochDay = today,
            isQuietAfterBedtime = true,
            houseFloor = HouseFloor.BASEMENT
        )
        val tasks = listOf(quietMainTask, topFloorTask, safetySystemTask)

        // Strictly silenced at or after 7:00 PM (19:00) and before 7:00 AM
        assertEquals(null, GentleReminderEvaluator.evaluateReminder(19, today, prefs, tasks, emptyMap()))
        assertEquals(null, GentleReminderEvaluator.evaluateReminder(22, today, prefs, tasks, emptyMap()))
        assertEquals(null, GentleReminderEvaluator.evaluateReminder(6, today, prefs, tasks, emptyMap()))

        // Morning window fires once per day
        val morning = GentleReminderEvaluator.evaluateReminder(8, today, prefs, tasks, emptyMap())
        assertNotNull(morning)
        assertEquals(GentleReminderEvaluator.SLOT_MORNING, morning!!.slotKey)
        assertEquals(
            null,
            GentleReminderEvaluator.evaluateReminder(
                9,
                today,
                prefs,
                tasks,
                mapOf(GentleReminderEvaluator.SLOT_MORNING to today)
            )
        )

        // Mid-day safety alert fires for due system maintenance
        val safety = GentleReminderEvaluator.evaluateReminder(12, today, prefs, tasks, emptyMap())
        assertNotNull(safety)
        assertEquals(GentleReminderEvaluator.SLOT_SAFETY, safety!!.slotKey)

        // Pre-bedtime launchpad nudge fires at 6 PM
        val evening = GentleReminderEvaluator.evaluateReminder(18, today, prefs, tasks, emptyMap())
        assertNotNull(evening)
        assertEquals(GentleReminderEvaluator.SLOT_EVENING, evening!!.slotKey)

        // Widget priority selector filters out loud & Top Floor tasks during evening quiet hours
        val quietWidgetTasks = HearthsteadWidgetUpdater.selectPriorityTasks(tasks, today, isQuietHours = true)
        assertTrue(quietWidgetTasks.none { it.houseFloor == HouseFloor.TOP_FLOOR })
        assertTrue(quietWidgetTasks.all { it.isQuietAfterBedtime })
        val daytimeWidgetTasks = HearthsteadWidgetUpdater.selectPriorityTasks(tasks, today, isQuietHours = false)
        assertEquals(3, daytimeWidgetTasks.size)
        assertEquals(topFloorTask.id, daytimeWidgetTasks.first().id)
    }

    @Test
    fun `deterministic seedIds match master catalog and replaceLocalFromServer atomically replaces local data`() = runTest {
        val today = 20_500L
        AuroraHomeSeeder.seedIfEmpty(db, today)
        AuroraHomeSeeder.applyMissionViejoPackIfNeeded(db, today)
        AuroraHomeSeeder.applyQuietPartner2PackIfNeeded(db, today)
        AuroraHomeSeeder.applyJoshuaCadyRoutineIfNeeded(db, today)
        AuroraHomeSeeder.applyJoshuaCadyChoreDivisionIfNeeded(db, today)
        AuroraHomeSeeder.applyExpandedCatalogPackIfNeeded(db, today)
        AuroraHomeSeeder.applyHouseLayoutPackIfNeeded(db, today)
        AuroraHomeSeeder.applyAdhdHouseholdPackIfNeeded(db, today)
        AuroraHomeSeeder.applySuppliesPackIfNeeded(db)

        val seededSystems = db.homeSystemDao().getAllSystemsOnce()
        val seededTasks = db.householdTaskDao().getAllTasksOnce()
        val seededSupplies = db.supplyItemDao().getAllSuppliesOnce()
        val seededToddler = db.toddlerChoreDao().observeAllToddlerChores().first()

        assertEquals(14, seededSystems.size)
        assertEquals(67, seededTasks.size)
        assertEquals(12, seededSupplies.size)
        assertEquals(6, seededToddler.size)
        assertTrue(seededSystems.all { it.syncId.startsWith("seed-sys-") })
        assertTrue(seededTasks.all { it.syncId.startsWith("seed-task-") })
        assertTrue(seededSupplies.all { it.syncId.startsWith("seed-supply-") })
        assertTrue(seededToddler.all { it.syncId.startsWith("seed-toddler-") })

        // Add an extra local-only task simulating pre-link state that should be replaced by server master catalog
        repository.addTask(
            title = "Local pre-link duplicate task",
            description = "",
            category = TaskCategory.DAILY_CHORE,
            season = null,
            systemId = null,
            assignee = PartnerRole.PARTNER_1,
            effortPoints = 1,
            cadenceDays = 1,
            todayEpochDay = today
        )
        assertTrue(repository.syncEngine.countPendingChanges() > 0)

        // Atomically replace local Room database with authoritative server snapshot
        val nowMs = System.currentTimeMillis()
        repository.syncEngine.replaceLocalFromServer(
            SyncPullPayload(
                systems = listOf(
                    RemoteHomeSystem(
                        syncId = "seed-sys-furnace",
                        name = "Furnace & Central AC",
                        category = "HVAC",
                        condition = SystemCondition.REFRESHED.name,
                        installEra = "Updated 2016",
                        modelOrSpec = "High-efficiency furnace",
                        filterOrSupplyNote = "16x25x1 MERV-11",
                        safetyOrWatchNote = "",
                        iconKey = "hvac",
                        houseFloor = HouseFloor.BASEMENT.name,
                        updatedAtMs = nowMs
                    )
                ),
                tasks = listOf(
                    RemoteHouseholdTask(
                        syncId = "seed-task-furnace-filter",
                        title = "Replace MERV-11 furnace filter",
                        description = "",
                        category = TaskCategory.SYSTEM_MAINTENANCE.name,
                        season = null,
                        systemSyncId = "seed-sys-furnace",
                        assignee = PartnerRole.PARTNER_1.name,
                        effortPoints = 1,
                        cadenceDays = 90,
                        nextDueEpochDay = today + 15L,
                        lastCompletedEpochDay = null,
                        auroraTip = "",
                        isSeasonalDoneThisCycle = false,
                        isQuietAfterBedtime = true,
                        alternatesPartners = false,
                        houseFloor = HouseFloor.BASEMENT.name,
                        updatedAtMs = nowMs
                    ),
                    RemoteHouseholdTask(
                        syncId = "deleted-tombstone-task",
                        title = "Should be ignored on full replace",
                        description = "",
                        category = TaskCategory.DAILY_CHORE.name,
                        season = null,
                        systemSyncId = null,
                        assignee = PartnerRole.PARTNER_1.name,
                        effortPoints = 1,
                        cadenceDays = 1,
                        nextDueEpochDay = today,
                        lastCompletedEpochDay = null,
                        auroraTip = "",
                        isSeasonalDoneThisCycle = false,
                        isQuietAfterBedtime = true,
                        alternatesPartners = false,
                        updatedAtMs = nowMs,
                        deletedAtMs = nowMs
                    )
                ),
                serviceLogs = listOf(
                    RemoteServiceLog(
                        syncId = "seed-log-furnace-baseline",
                        systemSyncId = "seed-sys-furnace",
                        performedEpochDay = today - 30L,
                        performedBy = PartnerRole.PARTNER_1.name,
                        summary = "Baseline furnace check",
                        costCents = 0,
                        notes = "",
                        updatedAtMs = nowMs
                    )
                ),
                supplyItems = listOf(
                    RemoteSupplyItem(
                        syncId = "seed-supply-furnace-filters",
                        name = "Furnace air filters",
                        category = SupplyCategory.HOME_SYSTEM.name,
                        specOrSize = "16x25x1 MERV-11",
                        quantityNote = "Keep 2",
                        systemSyncId = "seed-sys-furnace",
                        needsRestock = true,
                        markedLowBy = PartnerRole.PARTNER_2.name,
                        updatedAtMs = nowMs
                    )
                ),
                toddlerChores = listOf(
                    RemoteToddlerChore(
                        syncId = "seed-toddler-toys",
                        title = "Put toys in the basket",
                        encouragement = "Great job!",
                        iconKey = "toys",
                        starsEarnedThisWeek = 3,
                        completedToday = true,
                        updatedAtMs = nowMs
                    )
                )
            )
        )

        val systemsAfter = db.homeSystemDao().getAllSystemsOnce()
        val tasksAfter = db.householdTaskDao().getAllTasksOnce()
        val suppliesAfter = db.supplyItemDao().getAllSuppliesOnce()
        val toddlerAfter = db.toddlerChoreDao().observeAllToddlerChores().first()

        assertEquals(1, systemsAfter.size)
        assertEquals("seed-sys-furnace", systemsAfter.first().syncId)
        assertEquals(1, tasksAfter.size)
        assertEquals("seed-task-furnace-filter", tasksAfter.first().syncId)
        assertEquals(systemsAfter.first().id, tasksAfter.first().systemId)
        assertEquals(1, suppliesAfter.size)
        assertEquals(systemsAfter.first().id, suppliesAfter.first().systemId)
        assertTrue(suppliesAfter.first().needsRestock)
        assertEquals(1, toddlerAfter.size)
        assertEquals(3, toddlerAfter.first().starsEarnedThisWeek)
        assertEquals(1, db.serviceLogDao().observeLogsForSystem(systemsAfter.first().id).first().size)
        assertEquals(0, repository.syncEngine.countPendingChanges())
    }

    @Test
    fun `ensureSeeded skips local starter seeding when device is already connected to server`() = runTest {
        val prefsStore = HouseholdPreferencesStore(context)
        try {
            prefsStore.saveServerConnection(
                serverUrl = "https://hearthstead.example.com",
                userApiKey = "hs_test_secret_key_123456",
                authenticatedRole = PartnerRole.PARTNER_1,
                authenticatedUsername = "Joshua"
            )
            repository.ensureSeeded()
            assertEquals(0, db.homeSystemDao().countSystems())
            assertEquals(0, db.householdTaskDao().countTasks())
        } finally {
            prefsStore.disconnectServer()
        }
    }

    @Test
    fun `updateTask edits task fields, preserves syncId and due date, and marks task dirty for sync`() = runTest {
        val today = 20_400L
        val taskId = repository.addTask(
            title = "Replace furnace filter",
            description = "Old description",
            category = TaskCategory.SYSTEM_MAINTENANCE,
            season = null,
            systemId = null,
            assignee = PartnerRole.PARTNER_1,
            effortPoints = 1,
            cadenceDays = 90,
            auroraTip = "Original tip",
            isQuietAfterBedtime = false,
            alternatesPartners = false,
            isTemporary = false,
            houseFloor = HouseFloor.BASEMENT,
            isSurvivalEssential = false,
            microSteps = "Step 1\nStep 2",
            todayEpochDay = today
        )
        val original = db.householdTaskDao().getTaskById(taskId)!!
        // Simulate clean synced state before user edits via press-and-hold
        db.householdTaskDao().updateTask(original.copy(needsSync = false))
        val synced = db.householdTaskDao().getTaskById(taskId)!!
        assertFalse(synced.needsSync)

        repository.updateTask(
            task = synced,
            title = "Replace MERV-11 furnace filter",
            description = "Turn off thermostat first",
            category = TaskCategory.SYSTEM_MAINTENANCE,
            season = null,
            systemId = null,
            assignee = PartnerRole.PARTNER_2,
            effortPoints = 2,
            cadenceDays = 60,
            auroraTip = "Check airflow arrow",
            isQuietAfterBedtime = true,
            alternatesPartners = true,
            houseFloor = HouseFloor.SUB_MAIN,
            isSurvivalEssential = true,
            microSteps = "  Turn off HVAC  \n\nSwap filter  "
        )

        val updated = db.householdTaskDao().getTaskById(taskId)!!
        assertEquals(original.syncId, updated.syncId)
        assertEquals(today, updated.nextDueEpochDay)
        assertFalse(updated.isTemporary)
        assertEquals("Replace MERV-11 furnace filter", updated.title)
        assertEquals("Turn off thermostat first", updated.description)
        assertEquals(PartnerRole.PARTNER_2, updated.assignee)
        assertEquals(2, updated.effortPoints)
        assertEquals(60, updated.cadenceDays)
        assertEquals("Check airflow arrow", updated.auroraTip)
        assertTrue(updated.isQuietAfterBedtime)
        assertTrue(updated.alternatesPartners)
        assertEquals(HouseFloor.SUB_MAIN, updated.houseFloor)
        assertTrue(updated.isSurvivalEssential)
        assertEquals("Turn off HVAC\nSwap filter", updated.microSteps)
        assertTrue(updated.needsSync)
        assertTrue(updated.updatedAtMs > original.updatedAtMs)
    }
}
