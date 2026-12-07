package com.example.data.local

import com.example.data.model.ColoradoSeason
import com.example.data.model.HomeSystemEntity
import com.example.data.model.HouseFloor
import com.example.data.model.HouseholdTaskEntity
import com.example.data.model.PartnerRole
import com.example.data.model.ServiceLogEntity
import com.example.data.model.SystemCondition
import com.example.data.model.TaskCategory
import com.example.data.model.ToddlerChoreEntity
import com.example.util.DateUtils

object AuroraHomeSeeder {

    suspend fun seedIfEmpty(database: HearthsteadDatabase, today: Long = DateUtils.todayEpochDay()) {
        val systemDao = database.homeSystemDao()
        val taskDao = database.householdTaskDao()
        val logDao = database.serviceLogDao()
        val toddlerDao = database.toddlerChoreDao()

        if (systemDao.countSystems() == 0 && taskDao.countTasks() == 0) {
            val ovenId = systemDao.insertSystem(
                HomeSystemEntity(
                    name = "Electric Range & Oven",
                    category = "Kitchen Appliance",
                    condition = SystemCondition.AGING_WATCH,
                    installEra = "Est. 2000s / Early 2010s (Low-Spec)",
                    modelOrSpec = "Tap edit to record model # from drawer frame",
                    filterOrSupplyNote = "Range hood aluminum mesh grease filter; standard 6\"/8\" drip pans",
                    safetyOrWatchNote = "Aging Watch: Verify anti-tip bracket is anchored (3-year-old safety), check uneven bake temps, and log any element/switch issues to decide repair vs. replace.",
                    iconKey = "oven"
                )
            )
            val softenerId = systemDao.insertSystem(
                HomeSystemEntity(
                    name = "Water Softener",
                    category = "Water Treatment",
                    condition = SystemCondition.REFRESHED,
                    installEra = "Freshened Up",
                    modelOrSpec = "Brine tank + resin cylinder",
                    filterOrSupplyNote = "Solar or evaporated salt pellets (40 lb bags); keep 1/3 to 1/2 full",
                    safetyOrWatchNote = "Aurora water has moderate-to-hard Front Range minerals. Check for hardened salt bridges if water starts feeling filmy.",
                    iconKey = "water_softener"
                )
            )
            val radonId = systemDao.insertSystem(
                HomeSystemEntity(
                    name = "Radon Mitigation System",
                    category = "Air & Safety",
                    condition = SystemCondition.REFRESHED,
                    installEra = "Installed",
                    modelOrSpec = "Sub-slab depressurization + U-tube manometer",
                    filterOrSupplyNote = "No filter; re-test kit every 2 years (EPA Zone 1 Front Range)",
                    safetyOrWatchNote = "Aurora/Arapahoe County is high-radon Zone 1. Fluid columns in the U-tube gauge MUST sit at uneven levels—even levels mean the fan stopped.",
                    iconKey = "radon"
                )
            )
            val hvacId = systemDao.insertSystem(
                HomeSystemEntity(
                    name = "Furnace & Central AC",
                    category = "HVAC",
                    condition = SystemCondition.NEW,
                    installEra = "New Upgrade",
                    modelOrSpec = "Tap edit to add brand & filter slot size",
                    filterOrSupplyNote = "Furnace filter (common 16x25x1 or 20x25x1 MERV 11) every 60–90 days",
                    safetyOrWatchNote = "Replace filter more often during summer wildfire smoke. Keep outdoor AC condenser clear of cottonwood fluff and snow drifts.",
                    iconKey = "hvac"
                )
            )
            val waterHeaterId = systemDao.insertSystem(
                HomeSystemEntity(
                    name = "Water Heater",
                    category = "Plumbing",
                    condition = SystemCondition.NEW,
                    installEra = "New Upgrade",
                    modelOrSpec = "Tank water heater — set to 120°F",
                    filterOrSupplyNote = "Garden hose for annual sediment drain flush; check anode rod at year 3",
                    safetyOrWatchNote = "Confirm dial stays at 120°F to prevent scald burns for your 3-year-old. Annual flush prevents Front Range sediment buildup.",
                    iconKey = "water_heater"
                )
            )
            val dishwasherId = systemDao.insertSystem(
                HomeSystemEntity(
                    name = "Dishwasher",
                    category = "Kitchen Appliance",
                    condition = SystemCondition.NEW,
                    installEra = "New Upgrade",
                    modelOrSpec = "Tap edit to record model & warranty end date",
                    filterOrSupplyNote = "Rinse aid + monthly bottom filter trap rinse + quarterly cleaner tab",
                    safetyOrWatchNote = "Inspect under-sink shutoff valve and drain loop occasionally to protect 1980s kitchen subflooring.",
                    iconKey = "dishwasher"
                )
            )
            val fridgeId = systemDao.insertSystem(
                HomeSystemEntity(
                    name = "Refrigerator",
                    category = "Kitchen Appliance",
                    condition = SystemCondition.NEW,
                    installEra = "New (Replaced Failed Unit)",
                    modelOrSpec = "Tap edit to record water filter cartridge #",
                    filterOrSupplyNote = "Water/ice filter every 6 months; vacuum rear/bottom coils yearly",
                    safetyOrWatchNote = "Keep door gaskets clean so compressor runs efficiently in dry Colorado air. Keep a fridge thermometer near 37°F.",
                    iconKey = "fridge"
                )
            )

            logDao.insertLogs(
                listOf(
                    ServiceLogEntity(
                        systemId = ovenId,
                        performedEpochDay = today - 14,
                        performedBy = PartnerRole.PARTNER_1,
                        summary = "Baseline watch note logged",
                        costCents = 0,
                        notes = "Older 2000s/early 2010s low-spec electric unit. Working for now—tracking coil hotspots, seal wear, and anti-tip safety."
                    ),
                    ServiceLogEntity(
                        systemId = fridgeId,
                        performedEpochDay = today - 30,
                        performedBy = PartnerRole.PARTNER_2,
                        summary = "New refrigerator installed",
                        costCents = 0,
                        notes = "Replaced previous failed fridge. Set 6-month reminder for first water filter swap."
                    ),
                    ServiceLogEntity(
                        systemId = hvacId,
                        performedEpochDay = today - 45,
                        performedBy = PartnerRole.PARTNER_1,
                        summary = "Recent HVAC upgrade recorded",
                        costCents = 0,
                        notes = "New furnace and AC unit on board. Check filter every 60 days."
                    )
                )
            )

            val initialTasks = listOf(
                // Daily & Weekly Household Chores
                HouseholdTaskEntity(
                    title = "Kitchen reset & load dishwasher",
                    description = "Clear counters, wipe stove splash, and run the new dishwasher overnight.",
                    category = TaskCategory.DAILY_CHORE,
                    assignee = PartnerRole.PARTNER_1,
                    effortPoints = 1,
                    cadenceDays = 1,
                    nextDueEpochDay = today
                ),
                HouseholdTaskEntity(
                    title = "Toddler bath & bedtime routine",
                    description = "Warm bath, teeth brushing, and story time for your 3-year-old.",
                    category = TaskCategory.DAILY_CHORE,
                    assignee = PartnerRole.PARTNER_2,
                    effortPoints = 2,
                    cadenceDays = 1,
                    nextDueEpochDay = today
                ),
                HouseholdTaskEntity(
                    title = "Living room toy sweep & wipe-down",
                    description = "Quick 10-minute floor clear after toddler bedtime.",
                    category = TaskCategory.DAILY_CHORE,
                    assignee = PartnerRole.UNASSIGNED,
                    effortPoints = 1,
                    cadenceDays = 1,
                    nextDueEpochDay = today
                ),
                HouseholdTaskEntity(
                    title = "Laundry wash, dry & fold",
                    description = "Adult + toddler clothes and crib/bed linens.",
                    category = TaskCategory.WEEKLY_CHORE,
                    assignee = PartnerRole.PARTNER_2,
                    effortPoints = 2,
                    cadenceDays = 3,
                    nextDueEpochDay = today + 1
                ),
                HouseholdTaskEntity(
                    title = "Vacuum & mop high-traffic floors",
                    description = "Entryway, kitchen, dining area, and toddler play space.",
                    category = TaskCategory.WEEKLY_CHORE,
                    assignee = PartnerRole.PARTNER_1,
                    effortPoints = 3,
                    cadenceDays = 7,
                    nextDueEpochDay = today + 2
                ),
                HouseholdTaskEntity(
                    title = "Bathrooms scrub & mirror wipe",
                    description = "Sinks, toilets, tub rinse, and fresh hand towels.",
                    category = TaskCategory.WEEKLY_CHORE,
                    assignee = PartnerRole.UNASSIGNED,
                    effortPoints = 2,
                    cadenceDays = 7,
                    nextDueEpochDay = today + 3
                ),
                HouseholdTaskEntity(
                    title = "Trash & recycling bins to curb",
                    description = "Gather kitchen, bath, and diaper pails before pickup morning.",
                    category = TaskCategory.WEEKLY_CHORE,
                    assignee = PartnerRole.PARTNER_1,
                    effortPoints = 1,
                    cadenceDays = 7,
                    nextDueEpochDay = today + 1
                ),
                HouseholdTaskEntity(
                    title = "Weekly meal plan & grocery run",
                    description = "Plan 5 easy family dinners + toddler snacks.",
                    category = TaskCategory.WEEKLY_CHORE,
                    assignee = PartnerRole.PARTNER_2,
                    effortPoints = 3,
                    cadenceDays = 7,
                    nextDueEpochDay = today + 2
                ),

                // Linked Home System Maintenance Tasks
                HouseholdTaskEntity(
                    title = "Check radon manometer U-tube gauge",
                    description = "Confirm fluid columns sit at uneven heights and fan hums steadily.",
                    category = TaskCategory.SYSTEM_MAINTENANCE,
                    systemId = radonId,
                    assignee = PartnerRole.PARTNER_1,
                    effortPoints = 1,
                    cadenceDays = 30,
                    nextDueEpochDay = today - 1,
                    auroraTip = "Aurora is in EPA Radon Zone 1. A 15-second monthly glance confirms active suction under your 1980s slab."
                ),
                HouseholdTaskEntity(
                    title = "Check & top off water softener salt",
                    description = "Open brine lid, break any salt crust, and add pellets if below 1/3 full.",
                    category = TaskCategory.SYSTEM_MAINTENANCE,
                    systemId = softenerId,
                    assignee = PartnerRole.UNASSIGNED,
                    effortPoints = 2,
                    cadenceDays = 30,
                    nextDueEpochDay = today,
                    auroraTip = "Keeps scale out of your new water heater and dishwasher in Aurora's mineral-rich water."
                ),
                HouseholdTaskEntity(
                    title = "Replace furnace & AC air filter",
                    description = "Slide out old filter, check arrow direction, and write install date on rim.",
                    category = TaskCategory.SYSTEM_MAINTENANCE,
                    systemId = hvacId,
                    assignee = PartnerRole.PARTNER_1,
                    effortPoints = 1,
                    cadenceDays = 60,
                    nextDueEpochDay = today + 4,
                    auroraTip = "Protects your new HVAC blower from dry Front Range dust and summer wildfire smoke."
                ),
                HouseholdTaskEntity(
                    title = "Clean dishwasher bottom filter trap",
                    description = "Twist out cylinder filter, rinse under warm water, and wipe door gasket.",
                    category = TaskCategory.SYSTEM_MAINTENANCE,
                    systemId = dishwasherId,
                    assignee = PartnerRole.PARTNER_2,
                    effortPoints = 1,
                    cadenceDays = 30,
                    nextDueEpochDay = today + 5,
                    auroraTip = "Prevents toddler food debris buildup and keeps the new dishwasher draining quietly."
                ),
                HouseholdTaskEntity(
                    title = "Inspect 2000s oven coils, seal & anti-tip bracket",
                    description = "Check bake element for blisters, confirm door seal stays tight, and verify anti-tip stability.",
                    category = TaskCategory.SYSTEM_MAINTENANCE,
                    systemId = ovenId,
                    assignee = PartnerRole.UNASSIGNED,
                    effortPoints = 2,
                    cadenceDays = 90,
                    nextDueEpochDay = today + 2,
                    auroraTip = "Older low-spec electric ranges often lose oven gaskets or bake elements first—catching wear early avoids surprise failure."
                ),
                HouseholdTaskEntity(
                    title = "Swap refrigerator water & ice filter",
                    description = "Replace cartridge and flush 2 gallons of water through dispenser.",
                    category = TaskCategory.SYSTEM_MAINTENANCE,
                    systemId = fridgeId,
                    assignee = PartnerRole.PARTNER_2,
                    effortPoints = 1,
                    cadenceDays = 180,
                    nextDueEpochDay = today + 45,
                    auroraTip = "Keeps drinking water crisp and protects the new fridge's ice maker solenoid."
                ),
                HouseholdTaskEntity(
                    title = "Flush water heater & confirm 120°F dial",
                    description = "Drain sediment via bottom valve and test T&P relief valve gently.",
                    category = TaskCategory.SYSTEM_MAINTENANCE,
                    systemId = waterHeaterId,
                    assignee = PartnerRole.PARTNER_1,
                    effortPoints = 3,
                    cadenceDays = 365,
                    nextDueEpochDay = today + 30,
                    auroraTip = "Annual flushes extend tank life dramatically; 120°F protects your 3-year-old from hot tap scalds."
                ),

                // Aurora, CO 1980s Seasonal Checklists — SPRING
                HouseholdTaskEntity(
                    title = "Clean gutters & check 6 ft downspout extensions",
                    description = "Clear winter debris and verify water drains well away from foundation walls.",
                    category = TaskCategory.SEASONAL_AURORA,
                    season = ColoradoSeason.SPRING,
                    assignee = PartnerRole.PARTNER_1,
                    effortPoints = 3,
                    cadenceDays = 365,
                    nextDueEpochDay = today + 14,
                    auroraTip = "Aurora sits on expansive bentonite clay soil—pooling meltwater near a 1980s foundation can heave basement floors."
                ),
                HouseholdTaskEntity(
                    title = "Rinse outdoor AC condenser coils",
                    description = "Cut breaker, gently hose fins from inside out to clear cottonwood fluff.",
                    category = TaskCategory.SEASONAL_AURORA,
                    season = ColoradoSeason.SPRING,
                    systemId = hvacId,
                    assignee = PartnerRole.UNASSIGNED,
                    effortPoints = 2,
                    cadenceDays = 365,
                    nextDueEpochDay = today + 20,
                    auroraTip = "Front Range cottonwood season clogs AC fins quickly and forces your new compressor to overheat."
                ),
                HouseholdTaskEntity(
                    title = "Inspect south & west window caulk and trim",
                    description = "Look for cracked exterior caulk or peeling paint around 1980s window frames.",
                    category = TaskCategory.SEASONAL_AURORA,
                    season = ColoradoSeason.SPRING,
                    assignee = PartnerRole.PARTNER_2,
                    effortPoints = 2,
                    cadenceDays = 365,
                    nextDueEpochDay = today + 25,
                    auroraTip = "High-altitude Colorado UV at 5,400+ ft dries out caulk fast on south and west exposures."
                ),
                HouseholdTaskEntity(
                    title = "Post-hailstorm roof & flashing visual scan",
                    description = "Walk yard with binoculars after spring hail to check shingles, vents & siding.",
                    category = TaskCategory.SEASONAL_AURORA,
                    season = ColoradoSeason.SPRING,
                    assignee = PartnerRole.UNASSIGNED,
                    effortPoints = 1,
                    cadenceDays = 365,
                    nextDueEpochDay = today + 30,
                    auroraTip = "Aurora sits directly in the Front Range hail alley—documenting storm dates helps if insurance is ever needed."
                ),

                // SUMMER
                HouseholdTaskEntity(
                    title = "Clean electric range hood grease filter",
                    description = "Soak metal mesh filter in hot water and dish soap, then dry completely.",
                    category = TaskCategory.SEASONAL_AURORA,
                    season = ColoradoSeason.SUMMER,
                    systemId = ovenId,
                    assignee = PartnerRole.PARTNER_2,
                    effortPoints = 1,
                    cadenceDays = 180,
                    nextDueEpochDay = today + 40,
                    auroraTip = "Improves airflow above your older electric stove and cuts down lingering kitchen smoke."
                ),
                HouseholdTaskEntity(
                    title = "Inspect backyard fence posts & toddler gate latches",
                    description = "Check self-closing latch tension and loose posts after clay soil dries.",
                    category = TaskCategory.SEASONAL_AURORA,
                    season = ColoradoSeason.SUMMER,
                    assignee = PartnerRole.PARTNER_1,
                    effortPoints = 2,
                    cadenceDays = 365,
                    nextDueEpochDay = today + 45,
                    auroraTip = "Shrinking summer clay shifts gate frames—double-check toddler safety latches each summer."
                ),
                HouseholdTaskEntity(
                    title = "Check basement sump seal & radon pipe joints",
                    description = "Confirm caulk around radon slab penetration and sump lid remains airtight.",
                    category = TaskCategory.SEASONAL_AURORA,
                    season = ColoradoSeason.SUMMER,
                    systemId = radonId,
                    assignee = PartnerRole.UNASSIGNED,
                    effortPoints = 1,
                    cadenceDays = 365,
                    nextDueEpochDay = today + 50,
                    auroraTip = "Intact basement floor caulk boosts radon system efficiency and keeps summer storm dampness out."
                ),
                HouseholdTaskEntity(
                    title = "Clean water softener brine tank & venturi",
                    description = "Check for mushy salt buildup at bottom of tank and wipe salt level float.",
                    category = TaskCategory.SEASONAL_AURORA,
                    season = ColoradoSeason.SUMMER,
                    systemId = softenerId,
                    assignee = PartnerRole.PARTNER_1,
                    effortPoints = 2,
                    cadenceDays = 365,
                    nextDueEpochDay = today + 55,
                    auroraTip = "Prevents salt bridging so regeneration cycles keep working smoothly."
                ),

                // FALL
                HouseholdTaskEntity(
                    title = "Disconnect hoses & blowout sprinkler lines",
                    description = "Remove exterior hoses, shut off interior isolation valves, and winterize irrigation.",
                    category = TaskCategory.SEASONAL_AURORA,
                    season = ColoradoSeason.FALL,
                    assignee = PartnerRole.PARTNER_1,
                    effortPoints = 3,
                    cadenceDays = 365,
                    nextDueEpochDay = today + 7,
                    auroraTip = "CRITICAL in Aurora: Schedule sprinkler blowout before mid-October—an early 20°F Front Range freeze bursts copper backflow preventers."
                ),
                HouseholdTaskEntity(
                    title = "Test furnace heating cycle & swap filter",
                    description = "Run heat for 15 minutes on a cool evening before winter arrives.",
                    category = TaskCategory.SEASONAL_AURORA,
                    season = ColoradoSeason.FALL,
                    systemId = hvacId,
                    assignee = PartnerRole.PARTNER_2,
                    effortPoints = 1,
                    cadenceDays = 365,
                    nextDueEpochDay = today + 10,
                    auroraTip = "Catches igniter or thermostat quirks before the first Colorado snowstorm books out HVAC techs."
                ),
                HouseholdTaskEntity(
                    title = "Clean dryer vent duct to exterior cap",
                    description = "Disconnect flex hose, brush lint from wall duct, and check outdoor flapper.",
                    category = TaskCategory.SEASONAL_AURORA,
                    season = ColoradoSeason.FALL,
                    assignee = PartnerRole.UNASSIGNED,
                    effortPoints = 2,
                    cadenceDays = 365,
                    nextDueEpochDay = today + 14,
                    auroraTip = "1980s homes often have longer elbowed dryer vents that collect lint fast—major fire prevention win."
                ),
                HouseholdTaskEntity(
                    title = "Clear leaves from window wells & drainage swales",
                    description = "Remove fall leaves and confirm basement window well covers sit securely.",
                    category = TaskCategory.SEASONAL_AURORA,
                    season = ColoradoSeason.FALL,
                    assignee = PartnerRole.PARTNER_2,
                    effortPoints = 2,
                    cadenceDays = 365,
                    nextDueEpochDay = today + 18,
                    auroraTip = "Stops melting snow from backing up into 1980s basement window frames."
                ),

                // WINTER
                HouseholdTaskEntity(
                    title = "Test smoke & CO detectors + swap batteries",
                    description = "Press test button on every floor and check detector expiration dates.",
                    category = TaskCategory.SEASONAL_AURORA,
                    season = ColoradoSeason.WINTER,
                    assignee = PartnerRole.PARTNER_2,
                    effortPoints = 1,
                    cadenceDays = 180,
                    nextDueEpochDay = today,
                    auroraTip = "Essential when running gas furnace and water heater all winter with a 3-year-old sleeping upstairs."
                ),
                HouseholdTaskEntity(
                    title = "Clear snow from furnace & radon exterior pipes",
                    description = "After heavy Front Range snowstorms, clear drifts around PVC intake/exhaust vents.",
                    category = TaskCategory.SEASONAL_AURORA,
                    season = ColoradoSeason.WINTER,
                    systemId = hvacId,
                    assignee = PartnerRole.PARTNER_1,
                    effortPoints = 1,
                    cadenceDays = 90,
                    nextDueEpochDay = today + 2,
                    auroraTip = "Blocked PVC vents trigger safety shutoffs on modern high-efficiency furnaces."
                ),
                HouseholdTaskEntity(
                    title = "Check exterior-wall plumbing during sub-zero snaps",
                    description = "Open kitchen/bath cabinet doors along north walls when temps dip below 5°F.",
                    category = TaskCategory.SEASONAL_AURORA,
                    season = ColoradoSeason.WINTER,
                    assignee = PartnerRole.UNASSIGNED,
                    effortPoints = 1,
                    cadenceDays = 90,
                    nextDueEpochDay = today + 5,
                    auroraTip = "1980s Aurora insulation around garage-adjacent and north-wall pipes benefits from warm indoor airflow during Arctic blasts."
                ),
                HouseholdTaskEntity(
                    title = "Check 2000s electric oven temp accuracy",
                    description = "Test with an inexpensive oven thermometer at 350°F before big winter cooking.",
                    category = TaskCategory.SEASONAL_AURORA,
                    season = ColoradoSeason.WINTER,
                    systemId = ovenId,
                    assignee = PartnerRole.PARTNER_2,
                    effortPoints = 1,
                    cadenceDays = 365,
                    nextDueEpochDay = today + 12,
                    auroraTip = "Helps track thermostat drift on your older electric range and log if replacement should move up the budget."
                )
            )
            taskDao.insertTasks(initialTasks)
        }

        if (toddlerDao.countToddlerChores() == 0) {
            toddlerDao.insertToddlerChores(
                listOf(
                    ToddlerChoreEntity(
                        title = "Put toys in the bin",
                        encouragement = "Super tidy helper!",
                        iconKey = "toys",
                        starsEarnedThisWeek = 2,
                        completedToday = false
                    ),
                    ToddlerChoreEntity(
                        title = "Dirty clothes in hamper",
                        encouragement = "Great laundry toss!",
                        iconKey = "laundry",
                        starsEarnedThisWeek = 1,
                        completedToday = false
                    ),
                    ToddlerChoreEntity(
                        title = "Books back on shelf",
                        encouragement = "Cozy reading nook!",
                        iconKey = "books",
                        starsEarnedThisWeek = 1,
                        completedToday = false
                    ),
                    ToddlerChoreEntity(
                        title = "Match big socks",
                        encouragement = "Sock matching pro!",
                        iconKey = "socks",
                        starsEarnedThisWeek = 0,
                        completedToday = false
                    ),
                    ToddlerChoreEntity(
                        title = "Water plants with helper cup",
                        encouragement = "Happy thirsty plants!",
                        iconKey = "plants",
                        starsEarnedThisWeek = 1,
                        completedToday = false
                    ),
                    ToddlerChoreEntity(
                        title = "Wipe low table with cloth",
                        encouragement = "Sparkly clean table!",
                        iconKey = "wipe",
                        starsEarnedThisWeek = 0,
                        completedToday = false
                    )
                )
            )
        }
    }

    /**
     * Non-destructive upgrade tailored to a 1980s Mission Viejo, Aurora, CO tri-level home
     * with a finished basement, vinyl/aluminum siding, and a recently removed Golden Rain Tree.
     */
    suspend fun applyMissionViejoPackIfNeeded(
        database: HearthsteadDatabase,
        today: Long = DateUtils.todayEpochDay()
    ) {
        val systemDao = database.homeSystemDao()
        val taskDao = database.householdTaskDao()
        val logDao = database.serviceLogDao()

        val existingSystems = systemDao.getAllSystemsOnce()
        val systemsByName = existingSystems.associateBy { it.name }.toMutableMap()

        val triLevelId = systemsByName["Tri-Level Finished Basement & Envelope"]?.id ?: systemDao.insertSystem(
            HomeSystemEntity(
                name = "Tri-Level Finished Basement & Envelope",
                category = "Structure & Foundation",
                condition = SystemCondition.REFRESHED,
                installEra = "1980s Mission Viejo Tri-Level",
                modelOrSpec = "Multi-tiered foundation with finished lower basement",
                filterOrSupplyNote = "6 ft downspout extensions, basement window well covers, dehumidifier/hygrometer",
                safetyOrWatchNote = "Because the basement is finished, hidden moisture behind drywall or carpet edges is easy to miss. Check baseboards, closet corners, and grading after heavy rain or snowmelt.",
                iconKey = "trilevel"
            )
        )

        val sidingId = systemsByName["Vinyl / Aluminum Siding & Exterior"]?.id ?: systemDao.insertSystem(
            HomeSystemEntity(
                name = "Vinyl / Aluminum Siding & Exterior",
                category = "Exterior Cladding",
                condition = SystemCondition.REFRESHED,
                installEra = "Vinyl / Aluminum Siding",
                modelOrSpec = "Low-maintenance siding — tap edit to note panel color or profile",
                filterOrSupplyNote = "Exterior silicone caulk for hose bibs/vents; garden hose + soft brush (no high-pressure washers)",
                safetyOrWatchNote = "No wood-rot painting needed—main Mission Viejo risks are May–July hail dents/cracks, loose J-channels after Chinook winds, and worn caulk around exterior penetrations.",
                iconKey = "siding"
            )
        )

        val hadSewerTreeSystem = systemsByName.containsKey("Sewer Lateral & Former Tree Site")
        val sewerTreeId = systemsByName["Sewer Lateral & Former Tree Site"]?.id ?: systemDao.insertSystem(
            HomeSystemEntity(
                name = "Sewer Lateral & Former Tree Site",
                category = "Plumbing & Yard",
                condition = SystemCondition.AGING_WATCH,
                installEra = "1980s Lateral · Golden Rain Tree Removed",
                modelOrSpec = "Main sewer line to street + former Golden Rain Tree root zone",
                filterOrSupplyNote = "Periodic sewer scope inspection; topsoil to level clay depressions as stump roots decay",
                safetyOrWatchNote = "Golden Rain Trees drop dense seed pods that sprout volunteer seedlings for 2–3 springs after removal, and decaying roots can settle clay soil. Watch for slow drains or gurgling toilets on 1980s Mission Viejo sewer lines.",
                iconKey = "sewer_tree"
            )
        )

        if (!hadSewerTreeSystem) {
            logDao.insertLog(
                ServiceLogEntity(
                    systemId = sewerTreeId,
                    performedEpochDay = today - 7,
                    performedBy = PartnerRole.PARTNER_1,
                    summary = "Golden Rain Tree removed",
                    costCents = 0,
                    notes = "Mature Golden Rain Tree cut down. Tracking volunteer seedlings, clay soil settling over decaying roots, and scheduling a future sewer lateral check."
                )
            )
        }

        val hvacId = systemsByName["Furnace & Central AC"]?.id
        val existingTasks = taskDao.getAllTasksOnce()
        val existingTitles = existingTasks.map { it.title }.toMutableSet()

        // Upgrade generic Aurora tasks to Mission Viejo tri-level / vinyl-aluminum specifics if still present
        existingTasks.forEach { task ->
            when (task.title) {
                "Inspect south & west window caulk and trim" -> {
                    val newTitle = "Inspect vinyl/aluminum siding, J-channel & hail wear"
                    taskDao.updateTask(
                        task.copy(
                            title = newTitle,
                            description = "Walk perimeter for hail cracks/dents, wind-lifted panels, and caulk around hose bibs and vents.",
                            systemId = sidingId,
                            auroraTip = "Vinyl and aluminum skip wood rot, but Mission Viejo hailstorms and Chinook winds loosen J-channel and trim. Use a garden hose and soft brush—never high-pressure spray behind panels."
                        )
                    )
                    existingTitles.add(newTitle)
                }

                "Disconnect hoses & blowout sprinkler lines" -> {
                    taskDao.updateTask(
                        task.copy(
                            title = "Disconnect hoses & blowout sprinklers (by Oct 15)",
                            description = "Remove exterior hoses, shut off interior isolation valves, and complete blowout before Aurora Water's cutoff.",
                            auroraTip = "Aurora Water bans automated spray irrigation Oct 15 – Apr 30. Blow out lines before mid-October to prevent burst backflow preventers; hand-watering any replacement trees during dry winter spells is still allowed."
                        )
                    )
                }

                "Check basement sump seal & radon pipe joints" -> {
                    val newTitle = "Finished basement moisture, egress & radon seal walk"
                    taskDao.updateTask(
                        task.copy(
                            title = newTitle,
                            description = "Check finished basement baseboards, closet corners, carpet edges, window well covers, and radon pipe caulk.",
                            systemId = task.systemId ?: triLevelId,
                            auroraTip = "On Mission Viejo tri-levels with finished basements, hidden moisture behind lower-level drywall is easiest to catch right after summer downpours."
                        )
                    )
                    existingTitles.add(newTitle)
                }

                "Test smoke & CO detectors + swap batteries" -> {
                    taskDao.updateTask(
                        task.copy(
                            description = "Press test button on finished basement, main, and upper tri-level floors and check expiration dates.",
                            auroraTip = "Essential when running gas furnace and water heater all winter across all three levels with a 3-year-old upstairs."
                        )
                    )
                }
            }
        }

        // Add Mission Viejo tri-level & Golden Rain Tree specific tasks idempotently
        val additions = listOf(
            HouseholdTaskEntity(
                title = "Check former Golden Rain Tree site for sprouts & settling",
                description = "Pull tiny volunteer seedlings early and check for sunken clay soil spots near the old stump.",
                category = TaskCategory.SEASONAL_AURORA,
                season = ColoradoSeason.SPRING,
                systemId = sewerTreeId,
                assignee = PartnerRole.UNASSIGNED,
                effortPoints = 2,
                cadenceDays = 365,
                nextDueEpochDay = today + 16,
                auroraTip = "Golden Rain Trees sprout volunteers for 2–3 springs after removal, and decaying roots in Aurora clay can settle into puddles that drain toward your tri-level foundation."
            ),
            HouseholdTaskEntity(
                title = "Switch tri-level HVAC registers for summer cooling",
                description = "Open upper-bedroom supply vents wide and adjust lower-level dampers to push cool air upstairs.",
                category = TaskCategory.SEASONAL_AURORA,
                season = ColoradoSeason.SPRING,
                systemId = hvacId ?: triLevelId,
                assignee = PartnerRole.PARTNER_1,
                effortPoints = 1,
                cadenceDays = 365,
                nextDueEpochDay = today + 18,
                auroraTip = "1980s Mission Viejo tri-levels naturally trap heat on the upper floor—seasonal damper balancing takes 10 minutes and helps your new AC cool bedrooms evenly."
            ),
            HouseholdTaskEntity(
                title = "Switch tri-level HVAC registers for winter heating",
                description = "Open finished-basement and lower-level vents so rising warm air heats the home evenly.",
                category = TaskCategory.SEASONAL_AURORA,
                season = ColoradoSeason.FALL,
                systemId = hvacId ?: triLevelId,
                assignee = PartnerRole.PARTNER_2,
                effortPoints = 1,
                cadenceDays = 365,
                nextDueEpochDay = today + 12,
                auroraTip = "Directing extra heat to the finished basement and lower level keeps floors warm for your 3-year-old while preventing an overheated upstairs."
            ),
            HouseholdTaskEntity(
                title = "Monitor drains & plan sewer scope after tree removal",
                description = "Watch lower-level drains and basement toilets for slow flow or gurgling; log sewer scope date.",
                category = TaskCategory.SYSTEM_MAINTENANCE,
                systemId = sewerTreeId,
                assignee = PartnerRole.PARTNER_1,
                effortPoints = 1,
                cadenceDays = 180,
                nextDueEpochDay = today + 21,
                auroraTip = "Even after cutting down a mature yard tree in Mission Viejo, older roots inside a 1980s sewer lateral can dry out and snag debris—an occasional scope avoids basement backups."
            )
        ).filter { it.title !in existingTitles }

        if (additions.isNotEmpty()) {
            taskDao.insertTasks(additions)
        }
    }

    /**
     * Non-destructive upgrade tagging quiet after-bedtime tasks and ensuring Partner 2's
     * weekday chores can be done silently while the 3-year-old sleeps upstairs.
     */
    suspend fun applyQuietPartner2PackIfNeeded(
        database: HearthsteadDatabase,
        today: Long = DateUtils.todayEpochDay()
    ) {
        val taskDao = database.householdTaskDao()
        val existingTasks = taskDao.getAllTasksOnce()
        val existingTitles = existingTasks.map { it.title }.toMutableSet()

        existingTasks.forEach { task ->
            when (task.title) {
                "Laundry wash, dry & fold" -> {
                    val newTitle = "Quiet laundry fold & sort (after bedtime)"
                    taskDao.updateTask(
                        task.copy(
                            title = newTitle,
                            description = "Fold dry baskets quietly on the main floor after bedtime—save loud washer/dryer cycles for daytime.",
                            assignee = PartnerRole.PARTNER_2,
                            isQuietAfterBedtime = true
                        )
                    )
                    existingTitles.add(newTitle)
                }

                "Living room toy sweep & wipe-down" -> {
                    val newTitle = "Quiet living room toy reset & wipe"
                    taskDao.updateTask(
                        task.copy(
                            title = newTitle,
                            description = "Silently gather toys into bins and wipe sticky spots on the main floor while your 3-year-old sleeps.",
                            assignee = PartnerRole.PARTNER_2,
                            isQuietAfterBedtime = true
                        )
                    )
                    existingTitles.add(newTitle)
                }

                "Weekly meal plan & grocery run" -> {
                    val newTitle = "Quiet meal plan & grocery list order"
                    taskDao.updateTask(
                        task.copy(
                            title = newTitle,
                            description = "Plan 5 family dinners + toddler snacks and build the pickup/delivery cart quietly on a weeknight.",
                            assignee = PartnerRole.PARTNER_2,
                            isQuietAfterBedtime = true
                        )
                    )
                    existingTitles.add(newTitle)
                }

                "Kitchen reset & load dishwasher",
                "Bathrooms scrub & mirror wipe",
                "Clean dishwasher bottom filter trap",
                "Check radon manometer U-tube gauge",
                "Switch tri-level HVAC registers for winter heating" -> {
                    if (!task.isQuietAfterBedtime) {
                        taskDao.updateTask(task.copy(isQuietAfterBedtime = true))
                    }
                }
            }
        }

        val quietAdditions = listOf(
            HouseholdTaskEntity(
                title = "Quiet kitchen wipe-down & toddler lunch prep",
                description = "Wipe counters, set out tomorrow's toddler breakfast/snacks, and load the new dishwasher silently (use delay-start if needed).",
                category = TaskCategory.DAILY_CHORE,
                assignee = PartnerRole.PARTNER_2,
                effortPoints = 2,
                cadenceDays = 1,
                nextDueEpochDay = today,
                isQuietAfterBedtime = true
            ),
            HouseholdTaskEntity(
                title = "Quiet weekday mail, bills & home log check",
                description = "Sort mail, file appliance receipts, and jot down any filter sizes or repair notes while the house is peaceful.",
                category = TaskCategory.WEEKLY_CHORE,
                assignee = PartnerRole.PARTNER_2,
                effortPoints = 1,
                cadenceDays = 7,
                nextDueEpochDay = today + 1,
                isQuietAfterBedtime = true
            )
        ).filter { it.title !in existingTitles }

        if (quietAdditions.isNotEmpty()) {
            taskDao.insertTasks(quietAdditions)
        }
    }

    /**
     * Personalizes household routine for Joshua (Partner 1) and Cady (Partner 2):
     * assigns child lunch prep to Joshua and keeps Cady's evening kitchen reset quiet after bedtime.
     */
    suspend fun applyJoshuaCadyRoutineIfNeeded(
        database: HearthsteadDatabase,
        today: Long = DateUtils.todayEpochDay()
    ) {
        val taskDao = database.householdTaskDao()
        val existingTasks = taskDao.getAllTasksOnce()
        val existingTitles = existingTasks.map { it.title }.toMutableSet()

        existingTasks.forEach { task ->
            if (task.title == "Quiet kitchen wipe-down & toddler lunch prep") {
                val updatedTitle = "Quiet kitchen wipe-down & dishwasher load"
                taskDao.updateTask(
                    task.copy(
                        title = updatedTitle,
                        description = "Wipe counters and stove quietly and load the new dishwasher after bedtime (use delay-start if needed).",
                        assignee = PartnerRole.PARTNER_2,
                        effortPoints = 1,
                        isQuietAfterBedtime = true
                    )
                )
                existingTitles.add(updatedTitle)
            }
        }

        val lunchPrepTitle = "Toddler lunch & snack prep"
        if (lunchPrepTitle !in existingTitles) {
            taskDao.insertTask(
                HouseholdTaskEntity(
                    title = lunchPrepTitle,
                    description = "Pack tomorrow's toddler lunch, fruit, and easy grab-and-go snacks.",
                    category = TaskCategory.DAILY_CHORE,
                    assignee = PartnerRole.PARTNER_1,
                    effortPoints = 1,
                    cadenceDays = 1,
                    nextDueEpochDay = today,
                    isQuietAfterBedtime = true
                )
            )
        }
    }

    /**
     * Applies Joshua & Cady's confirmed chore division non-destructively:
     * - Joshua: Dinner cooking, groceries/meal plan, toddler lunch prep, bath/bedtime, trash, alternating floors.
     * - Cady: Quiet after-bedtime weekday chores (kitchen wipe-down, toy reset, laundry fold, mail/logs, pantry/toddler restock), alternating bathrooms.
     * - Mission Viejo home systems & seasonal checklists split evenly for weekends.
     */
    suspend fun applyJoshuaCadyChoreDivisionIfNeeded(
        database: HearthsteadDatabase,
        today: Long = DateUtils.todayEpochDay()
    ) {
        val taskDao = database.householdTaskDao()
        val existingTasks = taskDao.getAllTasksOnce()
        val existingTitles = existingTasks.map { it.title }.toMutableSet()

        val hasQuietKitchenReset = existingTasks.any {
            it.title == "Quiet kitchen wipe-down & dishwasher load"
        }

        // Track seasonal unassigned items per season so we split them 50/50 cleanly
        val seasonalAlternateToggle = mutableMapOf<ColoradoSeason, Boolean>()

        existingTasks.forEach { task ->
            when (task.title) {
                // Remove redundant daytime kitchen reset if Cady's quiet kitchen reset exists
                "Kitchen reset & load dishwasher" -> {
                    if (hasQuietKitchenReset) {
                        taskDao.softDeleteTaskById(task.id)
                    }
                }

                // Joshua handles meals & groceries
                "Quiet meal plan & grocery list order",
                "Weekly meal plan & grocery run" -> {
                    val newTitle = "Weekly meal plan & grocery run"
                    taskDao.updateTask(
                        task.copy(
                            title = newTitle,
                            description = "Plan 5 family dinners + toddler snacks and handle the weekly grocery shop.",
                            assignee = PartnerRole.PARTNER_1,
                            effortPoints = 3,
                            isQuietAfterBedtime = false
                        )
                    )
                    existingTitles.add(newTitle)
                }

                // Joshua handles toddler bath & bedtime
                "Toddler bath & bedtime routine" -> {
                    taskDao.updateTask(
                        task.copy(
                            assignee = PartnerRole.PARTNER_1,
                            effortPoints = 2
                        )
                    )
                }

                // Cady handles quiet after-bedtime evening kitchen reset
                "Quiet kitchen wipe-down & dishwasher load" -> {
                    taskDao.updateTask(
                        task.copy(
                            assignee = PartnerRole.PARTNER_2,
                            effortPoints = 2,
                            isQuietAfterBedtime = true
                        )
                    )
                }

                // Cady handles quiet after-bedtime toy reset
                "Quiet living room toy reset & wipe" -> {
                    taskDao.updateTask(
                        task.copy(
                            assignee = PartnerRole.PARTNER_2,
                            effortPoints = 1,
                            isQuietAfterBedtime = true
                        )
                    )
                }

                // Floors & Bathrooms alternate every other week (Joshua starts floors, Cady starts bathrooms)
                "Vacuum & mop high-traffic floors" -> {
                    taskDao.updateTask(
                        task.copy(
                            assignee = PartnerRole.PARTNER_1,
                            effortPoints = 3,
                            alternatesPartners = true,
                            isQuietAfterBedtime = false
                        )
                    )
                }

                "Bathrooms scrub & mirror wipe" -> {
                    taskDao.updateTask(
                        task.copy(
                            assignee = PartnerRole.PARTNER_2,
                            effortPoints = 2,
                            alternatesPartners = true,
                            isQuietAfterBedtime = true
                        )
                    )
                }

                // Weekend Mission Viejo system maintenance split evenly between Joshua & Cady
                "Check & top off water softener salt" -> {
                    taskDao.updateTask(task.copy(assignee = PartnerRole.PARTNER_2))
                }

                "Replace furnace & AC air filter" -> {
                    taskDao.updateTask(task.copy(assignee = PartnerRole.PARTNER_2))
                }

                "Inspect 2000s oven coils, seal & anti-tip bracket" -> {
                    taskDao.updateTask(task.copy(assignee = PartnerRole.PARTNER_1))
                }

                else -> {
                    // Split any remaining unassigned seasonal Mission Viejo weekend tasks evenly
                    if (task.category == TaskCategory.SEASONAL_AURORA && task.assignee == PartnerRole.UNASSIGNED && task.season != null) {
                        val assignToCady = seasonalAlternateToggle.getOrDefault(task.season, true)
                        seasonalAlternateToggle[task.season] = !assignToCady
                        taskDao.updateTask(
                            task.copy(
                                assignee = if (assignToCady) PartnerRole.PARTNER_2 else PartnerRole.PARTNER_1
                            )
                        )
                    }
                }
            }
        }

        val newChores = listOf(
            HouseholdTaskEntity(
                title = "Cook family dinner & kitchen prep",
                description = "Prep and cook weeknight family dinner + toddler-friendly portions.",
                category = TaskCategory.DAILY_CHORE,
                assignee = PartnerRole.PARTNER_1,
                effortPoints = 2,
                cadenceDays = 1,
                nextDueEpochDay = today,
                isQuietAfterBedtime = false
            ),
            HouseholdTaskEntity(
                title = "Quiet toddler supplies & pantry restock",
                description = "Quietly restock toddler snacks, wipes/diapers, pajamas, and bathroom paper goods after bedtime.",
                category = TaskCategory.WEEKLY_CHORE,
                assignee = PartnerRole.PARTNER_2,
                effortPoints = 1,
                cadenceDays = 7,
                nextDueEpochDay = today + 2,
                isQuietAfterBedtime = true
            )
        ).filter { it.title !in existingTitles }

        if (newChores.isNotEmpty()) {
            taskDao.insertTasks(newChores)
        }
    }

    /**
     * Non-destructive expanded catalog pack adding:
     * - Everyday chores: morning dishwasher unload (split with evening load), weekly fridge purge,
     *   per-person weekend laundry, towel swap, and alternating biweekly bed sheet swap.
     * - Seasonal outdoor care: lawn care (Summer) and Aurora snow shoveling & de-icing (Winter).
     * - 1980s Mission Viejo safety & leak prevention: Garage Door & Opener system + sensor/roller lube,
     *   washer hoses/under-sink valves/AC drain line check, and bathroom exhaust fans & tub caulk check.
     */
    suspend fun applyExpandedCatalogPackIfNeeded(
        database: HearthsteadDatabase,
        today: Long = DateUtils.todayEpochDay()
    ) {
        val systemDao = database.homeSystemDao()
        val taskDao = database.householdTaskDao()

        val existingSystems = systemDao.getAllSystemsOnce()
        val systemsByName = existingSystems.associateBy { it.name }

        val garageSystemId = systemsByName["Garage Door & Opener"]?.id ?: systemDao.insertSystem(
            HomeSystemEntity(
                name = "Garage Door & Opener",
                category = "Garage & Safety",
                condition = SystemCondition.REFRESHED,
                installEra = "1980s Garage Door",
                modelOrSpec = "Sectional door + auto-reverse photo-eye safety sensors",
                filterOrSupplyNote = "Silicone or white lithium garage door roller lube (never WD-40 on tracks); opener backup battery",
                safetyOrWatchNote = "Test photo-eye auto-reverse with a 2x4 block every 6 months—essential with a toddler near the driveway. Never adjust high-tension torsion springs yourself.",
                iconKey = "garage"
            )
        )

        val basementSystemId = systemsByName["Tri-Level Finished Basement & Envelope"]?.id
        val dishwasherSystemId = systemsByName["Dishwasher"]?.id
        val fridgeSystemId = systemsByName["Refrigerator"]?.id

        val existingTitles = taskDao.getAllTasksOnce().map { it.title }.toSet()

        val expandedTasks = listOf(
            // Split dishwasher routine (Partner 2 loads quietly after bedtime; Partner 1 unloads in the morning)
            HouseholdTaskEntity(
                title = "Morning dishwasher unload",
                description = "Unload clean dishes and toddler cups/plates in the morning so the sink stays clear all day (pairs with quiet evening load).",
                category = TaskCategory.DAILY_CHORE,
                systemId = dishwasherSystemId,
                assignee = PartnerRole.PARTNER_1,
                effortPoints = 1,
                cadenceDays = 1,
                nextDueEpochDay = today,
                isQuietAfterBedtime = false
            ),
            // Weekly fridge purge before grocery run
            HouseholdTaskEntity(
                title = "Weekly fridge purge & leftovers check",
                description = "Toss expired leftovers, wipe sticky produce drawers, and note staple items running low before the weekly grocery shop.",
                category = TaskCategory.WEEKLY_CHORE,
                systemId = fridgeSystemId,
                assignee = PartnerRole.PARTNER_1,
                effortPoints = 1,
                cadenceDays = 7,
                nextDueEpochDay = today + 2,
                isQuietAfterBedtime = true
            ),
            // Per-person weekend laundry
            HouseholdTaskEntity(
                title = "Partner 1 weekend laundry (wash, dry & fold)",
                description = "Wash, dry, fold, and put away Partner 1's personal laundry load over the weekend.",
                category = TaskCategory.WEEKLY_CHORE,
                assignee = PartnerRole.PARTNER_1,
                effortPoints = 2,
                cadenceDays = 7,
                nextDueEpochDay = today + 3,
                isQuietAfterBedtime = false
            ),
            HouseholdTaskEntity(
                title = "Partner 2 weekend laundry (wash, dry & fold)",
                description = "Wash, dry, fold, and put away Partner 2's personal laundry load over the weekend.",
                category = TaskCategory.WEEKLY_CHORE,
                assignee = PartnerRole.PARTNER_2,
                effortPoints = 2,
                cadenceDays = 7,
                nextDueEpochDay = today + 3,
                isQuietAfterBedtime = false
            ),
            // Towels & bed sheets
            HouseholdTaskEntity(
                title = "Bath & hand towel swap",
                description = "Swap bath towels, kitchen hand towels, and toddler hooded towels into the hamper and hang fresh sets.",
                category = TaskCategory.WEEKLY_CHORE,
                assignee = PartnerRole.PARTNER_2,
                effortPoints = 1,
                cadenceDays = 7,
                nextDueEpochDay = today + 4,
                isQuietAfterBedtime = true
            ),
            HouseholdTaskEntity(
                title = "Bed sheet swap & wash",
                description = "Strip, wash, and remake primary bed and toddler crib/bed sheets (alternates partners every two weeks).",
                category = TaskCategory.WEEKLY_CHORE,
                assignee = PartnerRole.PARTNER_1,
                effortPoints = 2,
                cadenceDays = 14,
                nextDueEpochDay = today + 5,
                isQuietAfterBedtime = false,
                alternatesPartners = true
            ),
            // Seasonal outdoor chores (Lawn care & Snow shoveling)
            HouseholdTaskEntity(
                title = "Lawn care: mow, edge & weed",
                description = "Mow front and backyard grass, trim sidewalk/fence edges, and pull walkway weeds.",
                category = TaskCategory.SEASONAL_AURORA,
                season = ColoradoSeason.SUMMER,
                assignee = PartnerRole.PARTNER_1,
                effortPoints = 2,
                cadenceDays = 7,
                nextDueEpochDay = today + 4,
                auroraTip = "Mission Viejo tip: Mow at 3 inches during Aurora summer heat to retain soil moisture and follow Aurora Water's watering-day schedule.",
                isQuietAfterBedtime = false,
                alternatesPartners = true
            ),
            HouseholdTaskEntity(
                title = "Snow shoveling & driveway/sidewalk de-icing",
                description = "Clear driveway, front steps, and public sidewalk after snowfall; spread pet- and concrete-safe ice melt.",
                category = TaskCategory.SEASONAL_AURORA,
                season = ColoradoSeason.WINTER,
                assignee = PartnerRole.PARTNER_2,
                effortPoints = 2,
                cadenceDays = 14,
                nextDueEpochDay = today + 3,
                auroraTip = "City of Aurora ordinance requires clearing public sidewalks within 24 hours after snowfall ends (48 hours for major storms).",
                isQuietAfterBedtime = false,
                alternatesPartners = true
            ),
            // 1980s Home & Safety Maintenance
            HouseholdTaskEntity(
                title = "Test garage door safety sensors & lube rollers",
                description = "Test auto-reverse with a 2x4 board, wipe photo-eye lenses, tighten loose hinge bolts, and spray silicone lube on steel rollers and hinges.",
                category = TaskCategory.SYSTEM_MAINTENANCE,
                systemId = garageSystemId,
                assignee = PartnerRole.PARTNER_1,
                effortPoints = 2,
                cadenceDays = 180,
                nextDueEpochDay = today + 10,
                auroraTip = "Use garage-door silicone/lithium spray on rollers and springs—skip WD-40 inside tracks. Confirm door reverses instantly for toddler safety.",
                isQuietAfterBedtime = false
            ),
            HouseholdTaskEntity(
                title = "Inspect washer hoses, under-sink valves & AC drain line",
                description = "Check washing machine braided hoses for bulges/drips, exercise under-sink shutoff valves gently, and flush the AC condensate drain line with vinegar.",
                category = TaskCategory.SYSTEM_MAINTENANCE,
                systemId = basementSystemId,
                assignee = PartnerRole.PARTNER_2,
                effortPoints = 2,
                cadenceDays = 180,
                nextDueEpochDay = today + 14,
                auroraTip = "1980s tri-level leak guard: A pinhole hose drip or clogged AC condensate pan can soak finished-basement drywall fast. Check behind the washer every 6 months.",
                isQuietAfterBedtime = true,
                alternatesPartners = true
            ),
            HouseholdTaskEntity(
                title = "Clean bathroom exhaust fans & inspect tub/shower caulk",
                description = "Vacuum dust from bathroom exhaust fan grilles/housings and inspect tub, shower surround, and sink perimeter caulk for hairline gaps.",
                category = TaskCategory.SYSTEM_MAINTENANCE,
                systemId = basementSystemId,
                assignee = PartnerRole.PARTNER_2,
                effortPoints = 2,
                cadenceDays = 180,
                nextDueEpochDay = today + 18,
                auroraTip = "1980s bathrooms trap steam quickly when fan grilles clog with lint. Re-caulk cracked tub joints with 100% silicone before water seeps into subfloors.",
                isQuietAfterBedtime = false
            )
        ).filter { it.title !in existingTitles }

        if (expandedTasks.isNotEmpty()) {
            taskDao.insertTasks(expandedTasks)
        }
    }

    /**
     * Non-destructive 4-level house layout upgrade:
     * - Adds Automatic Litterbox (Sub-Main), Wood Burning Stove & Chimney (Sub-Main), and
     *   Home Server Rack & 3D Printer Room (Basement).
     * - Adds the 4-day Open litterbox emptying chore, monthly litterbox deep-clean, wood stove
     *   ash/hearth & annual chimney sweep tasks, server/PC dust & 3D printer safety check, plus
     *   tailored Main Floor coat closet/play-kitchen and Sub-Main desks/craft/standing-shower chores.
     * - Backfills accurate HouseFloor tags on pre-existing systems & tasks still marked WHOLE_HOME.
     */
    suspend fun applyHouseLayoutPackIfNeeded(
        database: HearthsteadDatabase,
        today: Long = DateUtils.todayEpochDay()
    ) {
        val systemDao = database.homeSystemDao()
        val taskDao = database.householdTaskDao()

        val existingSystems = systemDao.getAllSystemsOnce()
        val systemsByName = existingSystems.associateBy { it.name }.toMutableMap()

        val litterboxId = systemsByName["Automatic Litterbox"]?.id ?: systemDao.insertSystem(
            HomeSystemEntity(
                name = "Automatic Litterbox",
                category = "Pet Care",
                condition = SystemCondition.NEW,
                installEra = "Smart Pet Appliance",
                modelOrSpec = "Self-cleaning automatic litterbox (Sub-Main cat area)",
                filterOrSupplyNote = "Waste drawer liners, activated carbon odor filters, clumping litter",
                safetyOrWatchNote = "Wipe optical/weight pinch-sensors during monthly deep-clean and verify child-lock or toddler clearance around the Sub-Main litter nook.",
                iconKey = "litterbox",
                houseFloor = HouseFloor.SUB_MAIN
            )
        )

        val woodStoveId = systemsByName["Wood Burning Stove & Chimney"]?.id ?: systemDao.insertSystem(
            HomeSystemEntity(
                name = "Wood Burning Stove & Chimney",
                category = "Heating & Fire Safety",
                condition = SystemCondition.REFRESHED,
                installEra = "Sub-Main Wood Stove",
                modelOrSpec = "Wood burning stove + insulated chimney flue",
                filterOrSupplyNote = "Galvanized metal ash bucket with tight lid, ceramic stove glass cleaner, door rope gasket, seasoned hardwood",
                safetyOrWatchNote = "Keep a toddler hearth gate secured whenever burning. Cool ashes outdoors in a lidded metal bucket for 72+ hours on non-combustible ground. Schedule annual CSIA chimney sweep and test CO/smoke detectors.",
                iconKey = "wood_stove",
                houseFloor = HouseFloor.SUB_MAIN
            )
        )

        val serverRoomId = systemsByName["Home Server Rack & 3D Printer Room"]?.id ?: systemDao.insertSystem(
            HomeSystemEntity(
                name = "Home Server Rack & 3D Printer Room",
                category = "Homelab & Workshop",
                condition = SystemCondition.NEW,
                installEra = "Basement Storage & Tech Room",
                modelOrSpec = "Unraid home server, UPS battery backup, 3D printer & enclosure",
                filterOrSupplyNote = "Compressed air, mesh PC/server dust filters, 3D printer HEPA + activated carbon filter, filament desiccant, UPS replacement battery",
                safetyOrWatchNote = "Verify basement room smoke detector and extinguisher clearance, check 3D printer enclosure ventilation/wiring, and run periodic UPS battery self-tests.",
                iconKey = "server_room",
                houseFloor = HouseFloor.BASEMENT
            )
        )

        val existingTasks = taskDao.getAllTasksOnce()
        val existingTitles = existingTasks.map { it.title }.toSet()

        val layoutTasks = listOf(
            HouseholdTaskEntity(
                title = "Empty automatic litterbox drawer & top off litter",
                description = "Pull and tie the full waste drawer liner, install a fresh bag, and top off clumping litter to the fill line.",
                category = TaskCategory.WEEKLY_CHORE,
                systemId = litterboxId,
                assignee = PartnerRole.UNASSIGNED,
                effortPoints = 1,
                cadenceDays = 4,
                nextDueEpochDay = today,
                auroraTip = "Open for either partner—emptying every 4 days (about twice a week) keeps the Sub-Main level fresh.",
                isQuietAfterBedtime = true,
                houseFloor = HouseFloor.SUB_MAIN
            ),
            HouseholdTaskEntity(
                title = "Deep-clean automatic litterbox globe, sensors & carbon filter",
                description = "Empty old litter, wash and thoroughly dry the globe, wipe pinch/optical sensors gently, and replace the carbon odor filter.",
                category = TaskCategory.SYSTEM_MAINTENANCE,
                systemId = litterboxId,
                assignee = PartnerRole.UNASSIGNED,
                effortPoints = 2,
                cadenceDays = 30,
                nextDueEpochDay = today + 10,
                auroraTip = "Monthly sensor wipes prevent mid-cycle faults and keep safety pinch detection reliable around pets and little hands.",
                isQuietAfterBedtime = false,
                houseFloor = HouseFloor.SUB_MAIN
            ),
            HouseholdTaskEntity(
                title = "Empty wood stove ash pan, clean glass & sweep hearth",
                description = "Scoop cold ashes into the lidded metal ash bucket outdoors, wipe stove glass once cool, and sweep bark/debris from the hearth.",
                category = TaskCategory.SEASONAL_AURORA,
                season = ColoradoSeason.WINTER,
                systemId = woodStoveId,
                assignee = PartnerRole.UNASSIGNED,
                effortPoints = 2,
                cadenceDays = 14,
                nextDueEpochDay = today + 4,
                auroraTip = "Fire safety: Embers stay live inside ash for up to 72 hours—always store ashes in a covered metal bucket outdoors away from siding and double-check the toddler hearth gate.",
                isQuietAfterBedtime = false,
                houseFloor = HouseFloor.SUB_MAIN
            ),
            HouseholdTaskEntity(
                title = "Annual chimney sweep, creosote & door gasket inspection",
                description = "Schedule or complete full chimney flue sweep, inspect for creosote buildup, test the door rope gasket seal, and verify Sub-Main CO/smoke alarms.",
                category = TaskCategory.SEASONAL_AURORA,
                season = ColoradoSeason.FALL,
                systemId = woodStoveId,
                assignee = PartnerRole.PARTNER_1,
                effortPoints = 3,
                cadenceDays = 365,
                nextDueEpochDay = today + 15,
                auroraTip = "Book a CSIA-certified sweep before Aurora's first freeze to prevent chimney fires and confirm a tight draft seal.",
                isQuietAfterBedtime = false,
                alternatesPartners = true,
                houseFloor = HouseFloor.SUB_MAIN
            ),
            HouseholdTaskEntity(
                title = "Clean server/PC dust filters, test UPS & check 3D printer safety",
                description = "Clean dust filters on the basement Unraid server and both Sub-Main desktop PCs, run a UPS battery self-test, check 3D printer HEPA/carbon filter & filament dryness, and test the room smoke detector.",
                category = TaskCategory.SYSTEM_MAINTENANCE,
                systemId = serverRoomId,
                assignee = PartnerRole.PARTNER_1,
                effortPoints = 2,
                cadenceDays = 90,
                nextDueEpochDay = today + 14,
                auroraTip = "Dry Front Range dust clogs server and desktop intakes fast; quarterly UPS and 3D printer filter/detector checks keep the basement lab safe.",
                isQuietAfterBedtime = true,
                houseFloor = HouseFloor.BASEMENT
            ),
            HouseholdTaskEntity(
                title = "Main Floor open coat closet, entryway & play-kitchen reset",
                description = "Hang jackets and line up shoes in the doorless front closet, clear the coffee table and ottoman, and sort play-kitchen accessories and toy boxes.",
                category = TaskCategory.WEEKLY_CHORE,
                assignee = PartnerRole.PARTNER_2,
                effortPoints = 1,
                cadenceDays = 7,
                nextDueEpochDay = today + 2,
                auroraTip = "With an open coat closet right by the front door, a quick weekly jacket & toy-box reset keeps the Main Floor feeling airy.",
                isQuietAfterBedtime = true,
                houseFloor = HouseFloor.MAIN_FLOOR
            ),
            HouseholdTaskEntity(
                title = "Sub-Main desks, craft room tidy & standing shower scrub",
                description = "Clear and wipe both desktop computer desks, tidy craft room supplies, and scrub the Sub-Main standing-only shower glass, walls, and drain.",
                category = TaskCategory.WEEKLY_CHORE,
                assignee = PartnerRole.PARTNER_2,
                effortPoints = 2,
                cadenceDays = 7,
                nextDueEpochDay = today + 3,
                auroraTip = "Keeping Sub-Main desks, craft space, and the standing shower on a shared weekly rhythm stops clutter from collecting downstairs.",
                isQuietAfterBedtime = true,
                alternatesPartners = true,
                houseFloor = HouseFloor.SUB_MAIN
            )
        ).filter { it.title !in existingTitles }

        if (layoutTasks.isNotEmpty()) {
            taskDao.insertTasks(layoutTasks)
        }

        // Non-destructively backfill HouseFloor on pre-existing systems still at WHOLE_HOME
        val systemFloorMap = mapOf(
            "Electric Range & Oven" to HouseFloor.MAIN_FLOOR,
            "Dishwasher" to HouseFloor.MAIN_FLOOR,
            "Refrigerator" to HouseFloor.MAIN_FLOOR,
            "Water Softener" to HouseFloor.BASEMENT,
            "Radon Mitigation System" to HouseFloor.BASEMENT,
            "Furnace & Central AC" to HouseFloor.BASEMENT,
            "Water Heater" to HouseFloor.BASEMENT,
            "Tri-Level Finished Basement & Envelope" to HouseFloor.BASEMENT,
            "Vinyl / Aluminum Siding & Exterior" to HouseFloor.EXTERIOR_GARAGE,
            "Sewer Lateral & Former Tree Site" to HouseFloor.EXTERIOR_GARAGE,
            "Garage Door & Opener" to HouseFloor.EXTERIOR_GARAGE
        )
        val nowMs = System.currentTimeMillis()
        systemDao.getAllSystemsOnce().forEach { system ->
            if (system.houseFloor == HouseFloor.WHOLE_HOME) {
                val inferred = systemFloorMap[system.name]
                if (inferred != null) {
                    systemDao.updateSystem(
                        system.copy(
                            houseFloor = inferred,
                            updatedAtMs = nowMs,
                            needsSync = true
                        )
                    )
                }
            }
        }

        // Non-destructively backfill HouseFloor on pre-existing tasks still at WHOLE_HOME
        val taskFloorMap = mapOf(
            // Top Floor (bedrooms, linen closet, full bath)
            "Toddler bath & bedtime routine" to HouseFloor.TOP_FLOOR,
            "Bathrooms scrub & mirror wipe" to HouseFloor.TOP_FLOOR,
            "Bath & hand towel swap" to HouseFloor.TOP_FLOOR,
            "Bed sheet swap & wash" to HouseFloor.TOP_FLOOR,
            "Clean bathroom exhaust fans & inspect tub/shower caulk" to HouseFloor.TOP_FLOOR,

            // Main Floor (family room, coat closet, dining, kitchen)
            "Kitchen reset & load dishwasher" to HouseFloor.MAIN_FLOOR,
            "Quiet kitchen wipe-down & toddler lunch prep" to HouseFloor.MAIN_FLOOR,
            "Quiet kitchen wipe-down & dishwasher load" to HouseFloor.MAIN_FLOOR,
            "Morning dishwasher unload" to HouseFloor.MAIN_FLOOR,
            "Cook family dinner & kitchen prep" to HouseFloor.MAIN_FLOOR,
            "Toddler lunch & snack prep" to HouseFloor.MAIN_FLOOR,
            "Living room toy sweep & wipe-down" to HouseFloor.MAIN_FLOOR,
            "Quiet living room toy reset & wipe" to HouseFloor.MAIN_FLOOR,
            "Quiet laundry fold & sort (after bedtime)" to HouseFloor.MAIN_FLOOR,
            "Weekly meal plan & grocery run" to HouseFloor.MAIN_FLOOR,
            "Quiet meal plan & grocery list order" to HouseFloor.MAIN_FLOOR,
            "Weekly fridge purge & leftovers check" to HouseFloor.MAIN_FLOOR,
            "Quiet toddler supplies & pantry restock" to HouseFloor.MAIN_FLOOR,
            "Clean dishwasher bottom filter trap" to HouseFloor.MAIN_FLOOR,
            "Inspect 2000s oven coils, seal & anti-tip bracket" to HouseFloor.MAIN_FLOOR,
            "Swap refrigerator water & ice filter" to HouseFloor.MAIN_FLOOR,
            "Clean electric range hood grease filter" to HouseFloor.MAIN_FLOOR,
            "Check 2000s electric oven temp accuracy" to HouseFloor.MAIN_FLOOR,

            // Basement (main area, utility room: furnace/washer/dryer/softener, server/3D printer room)
            "Laundry wash, dry & fold" to HouseFloor.BASEMENT,
            "Partner 1 weekend laundry (wash, dry & fold)" to HouseFloor.BASEMENT,
            "Partner 2 weekend laundry (wash, dry & fold)" to HouseFloor.BASEMENT,
            "Check radon manometer U-tube gauge" to HouseFloor.BASEMENT,
            "Check & top off water softener salt" to HouseFloor.BASEMENT,
            "Replace furnace & AC air filter" to HouseFloor.BASEMENT,
            "Flush water heater & confirm 120°F dial" to HouseFloor.BASEMENT,
            "Check basement sump seal & radon pipe joints" to HouseFloor.BASEMENT,
            "Finished basement moisture, egress & radon seal walk" to HouseFloor.BASEMENT,
            "Clean water softener brine tank & venturi" to HouseFloor.BASEMENT,
            "Test furnace heating cycle & swap filter" to HouseFloor.BASEMENT,
            "Clean dryer vent duct to exterior cap" to HouseFloor.BASEMENT,
            "Monitor drains & plan sewer scope after tree removal" to HouseFloor.BASEMENT,
            "Inspect washer hoses, under-sink valves & AC drain line" to HouseFloor.BASEMENT,

            // Exterior & Garage
            "Trash & recycling bins to curb" to HouseFloor.EXTERIOR_GARAGE,
            "Clean gutters & check 6 ft downspout extensions" to HouseFloor.EXTERIOR_GARAGE,
            "Rinse outdoor AC condenser coils" to HouseFloor.EXTERIOR_GARAGE,
            "Inspect south & west window caulk and trim" to HouseFloor.EXTERIOR_GARAGE,
            "Inspect vinyl/aluminum siding, J-channel & hail wear" to HouseFloor.EXTERIOR_GARAGE,
            "Post-hailstorm roof & flashing visual scan" to HouseFloor.EXTERIOR_GARAGE,
            "Inspect backyard fence posts & toddler gate latches" to HouseFloor.EXTERIOR_GARAGE,
            "Disconnect hoses & blowout sprinkler lines" to HouseFloor.EXTERIOR_GARAGE,
            "Disconnect hoses & blowout sprinklers (by Oct 15)" to HouseFloor.EXTERIOR_GARAGE,
            "Clear leaves from window wells & drainage swales" to HouseFloor.EXTERIOR_GARAGE,
            "Clear snow from furnace & radon exterior pipes" to HouseFloor.EXTERIOR_GARAGE,
            "Check former Golden Rain Tree site for sprouts & settling" to HouseFloor.EXTERIOR_GARAGE,
            "Lawn care: mow, edge & weed" to HouseFloor.EXTERIOR_GARAGE,
            "Snow shoveling & driveway/sidewalk de-icing" to HouseFloor.EXTERIOR_GARAGE,
            "Test garage door safety sensors & lube rollers" to HouseFloor.EXTERIOR_GARAGE
        )
        taskDao.getAllTasksOnce().forEach { task ->
            if (task.houseFloor == HouseFloor.WHOLE_HOME) {
                val inferred = taskFloorMap[task.title]
                if (inferred != null) {
                    taskDao.updateTask(
                        task.copy(
                            houseFloor = inferred,
                            updatedAtMs = nowMs,
                            needsSync = true
                        )
                    )
                }
            }
        }
    }
}
