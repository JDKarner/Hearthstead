package com.example.data.local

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
                    iconKey = "oven",
                    syncId = "seed-sys-oven"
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
                    iconKey = "water_softener",
                    syncId = "seed-sys-water-softener"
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
                    iconKey = "radon",
                    syncId = "seed-sys-radon"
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
                    iconKey = "hvac",
                    syncId = "seed-sys-hvac"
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
                    iconKey = "water_heater",
                    syncId = "seed-sys-water-heater"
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
                    iconKey = "dishwasher",
                    syncId = "seed-sys-dishwasher"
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
                    iconKey = "fridge",
                    syncId = "seed-sys-fridge"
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
                        notes = "Older 2000s/early 2010s low-spec electric unit. Working for now—tracking coil hotspots, seal wear, and anti-tip safety.",
                        vendorName = "DIY",
                        syncId = "seed-log-oven-baseline"
                    ),
                    ServiceLogEntity(
                        systemId = fridgeId,
                        performedEpochDay = today - 30,
                        performedBy = PartnerRole.PARTNER_2,
                        summary = "New refrigerator installed",
                        costCents = 0,
                        notes = "Replaced previous failed fridge. Set 6-month reminder for first water filter swap.",
                        vendorName = "DIY",
                        syncId = "seed-log-fridge-install"
                    ),
                    ServiceLogEntity(
                        systemId = hvacId,
                        performedEpochDay = today - 45,
                        performedBy = PartnerRole.PARTNER_1,
                        summary = "Recent HVAC upgrade recorded",
                        costCents = 0,
                        notes = "New furnace and AC unit on board. Check filter every 60 days.",
                        vendorName = "DIY",
                        syncId = "seed-log-hvac-upgrade"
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
                    nextDueEpochDay = today,
                    syncId = "seed-task-legacy-kitchen-reset"
                ),
                HouseholdTaskEntity(
                    title = "Toddler bath & bedtime routine",
                    description = "Warm bath, teeth brushing, and story time for your 3-year-old.",
                    category = TaskCategory.DAILY_CHORE,
                    assignee = PartnerRole.PARTNER_2,
                    effortPoints = 2,
                    cadenceDays = 1,
                    nextDueEpochDay = today,
                    syncId = "seed-task-toddler-bath-bedtime"
                ),
                HouseholdTaskEntity(
                    title = "Living room toy sweep & wipe-down",
                    description = "Quick 10-minute floor clear after toddler bedtime.",
                    category = TaskCategory.DAILY_CHORE,
                    assignee = PartnerRole.UNASSIGNED,
                    effortPoints = 1,
                    cadenceDays = 1,
                    nextDueEpochDay = today,
                    syncId = "seed-task-quiet-toy-reset"
                ),
                HouseholdTaskEntity(
                    title = "Laundry wash, dry & fold",
                    description = "Adult + toddler clothes and crib/bed linens.",
                    category = TaskCategory.WEEKLY_CHORE,
                    assignee = PartnerRole.PARTNER_2,
                    effortPoints = 2,
                    cadenceDays = 3,
                    nextDueEpochDay = today + 1,
                    syncId = "seed-task-quiet-laundry-fold"
                ),
                HouseholdTaskEntity(
                    title = "Vacuum & mop high-traffic floors",
                    description = "Entryway, kitchen, dining area, and toddler play space.",
                    category = TaskCategory.WEEKLY_CHORE,
                    assignee = PartnerRole.PARTNER_1,
                    effortPoints = 3,
                    cadenceDays = 7,
                    nextDueEpochDay = today + 2,
                    syncId = "seed-task-legacy-vacuum-mop"
                ),
                HouseholdTaskEntity(
                    title = "Bathrooms scrub & mirror wipe",
                    description = "Sinks, toilets, tub rinse, and fresh hand towels.",
                    category = TaskCategory.WEEKLY_CHORE,
                    assignee = PartnerRole.UNASSIGNED,
                    effortPoints = 2,
                    cadenceDays = 7,
                    nextDueEpochDay = today + 3,
                    syncId = "seed-task-bathrooms-scrub"
                ),
                HouseholdTaskEntity(
                    title = "Trash & recycling bins to curb",
                    description = "Gather kitchen, bath, and diaper pails before pickup morning.",
                    category = TaskCategory.WEEKLY_CHORE,
                    assignee = PartnerRole.PARTNER_1,
                    effortPoints = 1,
                    cadenceDays = 7,
                    nextDueEpochDay = today + 1,
                    syncId = "seed-task-trash-curb"
                ),
                HouseholdTaskEntity(
                    title = "Weekly meal plan & grocery run",
                    description = "Plan 5 easy family dinners + toddler snacks.",
                    category = TaskCategory.WEEKLY_CHORE,
                    assignee = PartnerRole.PARTNER_2,
                    effortPoints = 3,
                    cadenceDays = 7,
                    nextDueEpochDay = today + 2,
                    syncId = "seed-task-legacy-meal-grocery"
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
                    auroraTip = "Aurora is in EPA Radon Zone 1. A 15-second monthly glance confirms active suction under your 1980s slab.",
                    syncId = "seed-task-radon-gauge"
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
                    auroraTip = "Keeps scale out of your new water heater and dishwasher in Aurora's mineral-rich water.",
                    syncId = "seed-task-softener-salt"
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
                    auroraTip = "Protects your new HVAC blower from dry Front Range dust and summer wildfire smoke.",
                    syncId = "seed-task-furnace-filter"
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
                    auroraTip = "Prevents toddler food debris buildup and keeps the new dishwasher draining quietly.",
                    syncId = "seed-task-dishwasher-filter"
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
                    auroraTip = "Older low-spec electric ranges often lose oven gaskets or bake elements first—catching wear early avoids surprise failure.",
                    syncId = "seed-task-oven-inspect"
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
                    auroraTip = "Keeps drinking water crisp and protects the new fridge's ice maker solenoid.",
                    syncId = "seed-task-fridge-filter"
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
                    auroraTip = "Annual flushes extend tank life dramatically; 120°F protects your 3-year-old from hot tap scalds.",
                    syncId = "seed-task-water-heater-flush"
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
                    auroraTip = "Aurora sits on expansive bentonite clay soil—pooling meltwater near a 1980s foundation can heave basement floors.",
                    syncId = "seed-task-spring-gutters"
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
                    auroraTip = "Front Range cottonwood season clogs AC fins quickly and forces your new compressor to overheat.",
                    syncId = "seed-task-spring-ac-coils"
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
                    auroraTip = "High-altitude Colorado UV at 5,400+ ft dries out caulk fast on south and west exposures.",
                    syncId = "seed-task-spring-siding-hail"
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
                    auroraTip = "Aurora sits directly in the Front Range hail alley—documenting storm dates helps if insurance is ever needed.",
                    syncId = "seed-task-spring-roof-hail"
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
                    auroraTip = "Improves airflow above your older electric stove and cuts down lingering kitchen smoke.",
                    syncId = "seed-task-summer-range-hood"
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
                    auroraTip = "Shrinking summer clay shifts gate frames—double-check toddler safety latches each summer.",
                    syncId = "seed-task-summer-fence-gates"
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
                    auroraTip = "Intact basement floor caulk boosts radon system efficiency and keeps summer storm dampness out.",
                    syncId = "seed-task-summer-basement-moisture"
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
                    auroraTip = "Prevents salt bridging so regeneration cycles keep working smoothly.",
                    syncId = "seed-task-summer-brine-tank"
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
                    auroraTip = "CRITICAL in Aurora: Schedule sprinkler blowout before mid-October—an early 20°F Front Range freeze bursts copper backflow preventers.",
                    syncId = "seed-task-fall-sprinklers"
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
                    auroraTip = "Catches igniter or thermostat quirks before the first Colorado snowstorm books out HVAC techs.",
                    syncId = "seed-task-fall-furnace-test"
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
                    auroraTip = "1980s homes often have longer elbowed dryer vents that collect lint fast—major fire prevention win.",
                    syncId = "seed-task-fall-dryer-vent"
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
                    auroraTip = "Stops melting snow from backing up into 1980s basement window frames.",
                    syncId = "seed-task-fall-window-wells"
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
                    auroraTip = "Essential when running gas furnace and water heater all winter with a 3-year-old sleeping upstairs.",
                    syncId = "seed-task-winter-smoke-co"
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
                    auroraTip = "Blocked PVC vents trigger safety shutoffs on modern high-efficiency furnaces.",
                    syncId = "seed-task-winter-furnace-vents"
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
                    auroraTip = "1980s Aurora insulation around garage-adjacent and north-wall pipes benefits from warm indoor airflow during Arctic blasts.",
                    syncId = "seed-task-winter-north-pipes"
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
                    auroraTip = "Helps track thermostat drift on your older electric range and log if replacement should move up the budget.",
                    syncId = "seed-task-winter-oven-temp"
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
                        completedToday = false,
                        syncId = "seed-toddler-toys-bin"
                    ),
                    ToddlerChoreEntity(
                        title = "Dirty clothes in hamper",
                        encouragement = "Great laundry toss!",
                        iconKey = "laundry",
                        starsEarnedThisWeek = 1,
                        completedToday = false,
                        syncId = "seed-toddler-clothes-hamper"
                    ),
                    ToddlerChoreEntity(
                        title = "Books back on shelf",
                        encouragement = "Cozy reading nook!",
                        iconKey = "books",
                        starsEarnedThisWeek = 1,
                        completedToday = false,
                        syncId = "seed-toddler-books-shelf"
                    ),
                    ToddlerChoreEntity(
                        title = "Match big socks",
                        encouragement = "Sock matching pro!",
                        iconKey = "socks",
                        starsEarnedThisWeek = 0,
                        completedToday = false,
                        syncId = "seed-toddler-match-socks"
                    ),
                    ToddlerChoreEntity(
                        title = "Water plants with helper cup",
                        encouragement = "Happy thirsty plants!",
                        iconKey = "plants",
                        starsEarnedThisWeek = 1,
                        completedToday = false,
                        syncId = "seed-toddler-water-plants"
                    ),
                    ToddlerChoreEntity(
                        title = "Wipe low table with cloth",
                        encouragement = "Sparkly clean table!",
                        iconKey = "wipe",
                        starsEarnedThisWeek = 0,
                        completedToday = false,
                        syncId = "seed-toddler-wipe-table"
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
                iconKey = "trilevel",
                syncId = "seed-sys-trilevel"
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
                iconKey = "siding",
                syncId = "seed-sys-siding"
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
                iconKey = "sewer_tree",
                syncId = "seed-sys-sewer-tree"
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
                    notes = "Mature Golden Rain Tree cut down. Tracking volunteer seedlings, clay soil settling over decaying roots, and scheduling a future sewer lateral check.",
                    vendorName = "DIY",
                    syncId = "seed-log-tree-removed"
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
                auroraTip = "Golden Rain Trees sprout volunteers for 2–3 springs after removal, and decaying roots in Aurora clay can settle into puddles that drain toward your tri-level foundation.",
                syncId = "seed-task-spring-tree-sprouts"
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
                auroraTip = "1980s Mission Viejo tri-levels naturally trap heat on the upper floor—seasonal damper balancing takes 10 minutes and helps your new AC cool bedrooms evenly.",
                syncId = "seed-task-spring-hvac-dampers"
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
                auroraTip = "Directing extra heat to the finished basement and lower level keeps floors warm for your 3-year-old while preventing an overheated upstairs.",
                syncId = "seed-task-fall-hvac-dampers"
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
                auroraTip = "Even after cutting down a mature yard tree in Mission Viejo, older roots inside a 1980s sewer lateral can dry out and snag debris—an occasional scope avoids basement backups.",
                syncId = "seed-task-sewer-scope"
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
                isQuietAfterBedtime = true,
                syncId = "seed-task-quiet-kitchen-wipe"
            ),
            HouseholdTaskEntity(
                title = "Quiet weekday mail, bills & home log check",
                description = "Sort mail, file appliance receipts, and jot down any filter sizes or repair notes while the house is peaceful.",
                category = TaskCategory.WEEKLY_CHORE,
                assignee = PartnerRole.PARTNER_2,
                effortPoints = 1,
                cadenceDays = 7,
                nextDueEpochDay = today + 1,
                isQuietAfterBedtime = true,
                syncId = "seed-task-quiet-mail-bills"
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
                    isQuietAfterBedtime = true,
                    syncId = "seed-task-toddler-lunch-prep"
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
                isQuietAfterBedtime = false,
                syncId = "seed-task-cook-dinner"
            ),
            HouseholdTaskEntity(
                title = "Quiet toddler supplies & pantry restock",
                description = "Quietly restock toddler snacks, wipes/diapers, pajamas, and bathroom paper goods after bedtime.",
                category = TaskCategory.WEEKLY_CHORE,
                assignee = PartnerRole.PARTNER_2,
                effortPoints = 1,
                cadenceDays = 7,
                nextDueEpochDay = today + 2,
                isQuietAfterBedtime = true,
                syncId = "seed-task-quiet-toddler-pantry"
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
                iconKey = "garage",
                syncId = "seed-sys-garage"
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
                isQuietAfterBedtime = false,
                syncId = "seed-task-morning-dishwasher-unload"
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
                isQuietAfterBedtime = true,
                syncId = "seed-task-fridge-purge"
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
                isQuietAfterBedtime = false,
                syncId = "seed-task-p1-weekend-laundry"
            ),
            HouseholdTaskEntity(
                title = "Partner 2 weekend laundry (wash, dry & fold)",
                description = "Wash, dry, fold, and put away Partner 2's personal laundry load over the weekend.",
                category = TaskCategory.WEEKLY_CHORE,
                assignee = PartnerRole.PARTNER_2,
                effortPoints = 2,
                cadenceDays = 7,
                nextDueEpochDay = today + 3,
                isQuietAfterBedtime = false,
                syncId = "seed-task-p2-weekend-laundry"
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
                isQuietAfterBedtime = true,
                syncId = "seed-task-towel-swap"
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
                alternatesPartners = true,
                syncId = "seed-task-bed-sheets"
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
                alternatesPartners = true,
                syncId = "seed-task-summer-lawn-care"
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
                alternatesPartners = true,
                syncId = "seed-task-winter-snow-shovel"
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
                isQuietAfterBedtime = false,
                syncId = "seed-task-garage-sensors"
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
                alternatesPartners = true,
                syncId = "seed-task-washer-hoses-ac-drain"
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
                isQuietAfterBedtime = false,
                syncId = "seed-task-bath-fans-caulk"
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
                houseFloor = HouseFloor.SUB_MAIN,
                syncId = "seed-sys-litterbox"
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
                houseFloor = HouseFloor.SUB_MAIN,
                syncId = "seed-sys-wood-stove"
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
                houseFloor = HouseFloor.BASEMENT,
                syncId = "seed-sys-server-room"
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
                houseFloor = HouseFloor.SUB_MAIN,
                syncId = "seed-task-empty-litterbox"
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
                houseFloor = HouseFloor.SUB_MAIN,
                syncId = "seed-task-litterbox-deep-clean"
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
                houseFloor = HouseFloor.SUB_MAIN,
                syncId = "seed-task-winter-wood-stove-ash"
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
                houseFloor = HouseFloor.SUB_MAIN,
                syncId = "seed-task-fall-chimney-sweep"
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
                houseFloor = HouseFloor.BASEMENT,
                syncId = "seed-task-legacy-server-3d"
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
                houseFloor = HouseFloor.MAIN_FLOOR,
                syncId = "seed-task-legacy-main-closet-play"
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
                houseFloor = HouseFloor.SUB_MAIN,
                syncId = "seed-task-legacy-submain-bundle"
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

    /**
     * Non-destructive ADHD-friendly executive function upgrade:
     * 1. Splits 5 large multi-part chores into 10 focused 5–10 minute tasks (soft-deleting old bundled rows).
     * 2. Adds 5 ADHD blind-spot chores (doom pile sweep, cup/bottle/car trash roundup, evening launchpad reset,
     *    med refills/supply/subscription audit, craft room & 3D printer unfinished project reset).
     * 3. Backfills Low-Battery Day `isSurvivalEssential` flags on core essentials.
     * 4. Backfills tappable `microSteps` checklists on multi-step chores & home maintenance tasks.
     */
    suspend fun applyAdhdHouseholdPackIfNeeded(
        database: HearthsteadDatabase,
        today: Long = DateUtils.todayEpochDay()
    ) {
        val systemDao = database.homeSystemDao()
        val taskDao = database.householdTaskDao()
        val nowMs = System.currentTimeMillis()

        val serverRoomId = systemDao.getAllSystemsOnce()
            .firstOrNull { it.name == "Home Server Rack & 3D Printer Room" }
            ?.id

        val existingTasks = taskDao.getAllTasksOnce()
        val existingTitles = existingTasks.map { it.title }.toMutableSet()
        val splitReplacements = mutableListOf<HouseholdTaskEntity>()

        // 1. Split 5 large bundled chores into bite-sized 5–10 minute tasks
        existingTasks.forEach { task ->
            when (task.title) {
                "Vacuum & mop high-traffic floors" -> {
                    taskDao.softDeleteTaskById(task.id, nowMs)
                    splitReplacements.add(
                        HouseholdTaskEntity(
                            title = "Vacuum Main & Sub-Main floors",
                            description = "Quick vacuum pass over family room rug, dining area, and Sub-Main traffic lanes.",
                            category = TaskCategory.WEEKLY_CHORE,
                            assignee = PartnerRole.PARTNER_1,
                            effortPoints = 2,
                            cadenceDays = 7,
                            nextDueEpochDay = task.nextDueEpochDay,
                            isQuietAfterBedtime = false,
                            alternatesPartners = true,
                            houseFloor = HouseFloor.MAIN_FLOOR,
                            microSteps = "Pick up floor toys & loose cords\nVacuum Main Floor rug & dining area\nVacuum Sub-Main traffic lanes",
                            syncId = "seed-task-vacuum-floors"
                        )
                    )
                    splitReplacements.add(
                        HouseholdTaskEntity(
                            title = "Quick mop kitchen, dining & entryway",
                            description = "Fast 5–10 minute damp mop of kitchen tiles, dining spills, and front entryway.",
                            category = TaskCategory.WEEKLY_CHORE,
                            assignee = PartnerRole.PARTNER_2,
                            effortPoints = 1,
                            cadenceDays = 7,
                            nextDueEpochDay = task.nextDueEpochDay,
                            isQuietAfterBedtime = true,
                            alternatesPartners = true,
                            houseFloor = HouseFloor.MAIN_FLOOR,
                            microSteps = "Sweep crumbs from kitchen & dining\nSpray-mop entryway, dining & kitchen floor\nRinse pad and hang dry",
                            syncId = "seed-task-mop-floors"
                        )
                    )
                }

                "Sub-Main desks, craft room tidy & standing shower scrub" -> {
                    taskDao.softDeleteTaskById(task.id, nowMs)
                    splitReplacements.add(
                        HouseholdTaskEntity(
                            title = "Sub-Main computer desks wipe & clear",
                            description = "Clear mugs/trash and wipe down both Sub-Main desktop computer workstations.",
                            category = TaskCategory.WEEKLY_CHORE,
                            assignee = PartnerRole.UNASSIGNED,
                            effortPoints = 1,
                            cadenceDays = 7,
                            nextDueEpochDay = task.nextDueEpochDay,
                            isQuietAfterBedtime = true,
                            houseFloor = HouseFloor.SUB_MAIN,
                            microSteps = "Clear cups & wrappers from both desks\nWipe keyboards, mousepads & desk tops\nTuck loose cables and pens",
                            syncId = "seed-task-submain-desks"
                        )
                    )
                    splitReplacements.add(
                        HouseholdTaskEntity(
                            title = "Sub-Main standing shower glass & drain scrub",
                            description = "Quick scrub of the Sub-Main standing-only shower glass, walls, and drain trap.",
                            category = TaskCategory.WEEKLY_CHORE,
                            assignee = PartnerRole.PARTNER_2,
                            effortPoints = 1,
                            cadenceDays = 7,
                            nextDueEpochDay = task.nextDueEpochDay,
                            isQuietAfterBedtime = true,
                            alternatesPartners = true,
                            houseFloor = HouseFloor.SUB_MAIN,
                            microSteps = "Clear hair from standing shower drain\nSpray & wipe shower glass and walls\nRinse floor & hang fresh towel",
                            syncId = "seed-task-submain-shower"
                        )
                    )
                }

                "Main Floor open coat closet, entryway & play-kitchen reset" -> {
                    taskDao.softDeleteTaskById(task.id, nowMs)
                    splitReplacements.add(
                        HouseholdTaskEntity(
                            title = "Open front coat closet & shoe rack edit",
                            description = "Hang coats and line up everyday shoes in the doorless Main Floor jacket closet.",
                            category = TaskCategory.WEEKLY_CHORE,
                            assignee = PartnerRole.PARTNER_2,
                            effortPoints = 1,
                            cadenceDays = 7,
                            nextDueEpochDay = task.nextDueEpochDay,
                            auroraTip = "Keeping the open closet pared down to current-season coats makes the front room feel calmer instantly.",
                            isQuietAfterBedtime = true,
                            houseFloor = HouseFloor.MAIN_FLOOR,
                            microSteps = "Hang fallen jackets & hoodies\nLine up everyday shoes on rack\nMove out-of-season gear downstairs",
                            syncId = "seed-task-open-coat-closet"
                        )
                    )
                    splitReplacements.add(
                        HouseholdTaskEntity(
                            title = "Play-kitchen & toy box 5-min reset",
                            description = "Toss play-kitchen pieces back in place, fill misc toy boxes, and clear the ottoman.",
                            category = TaskCategory.WEEKLY_CHORE,
                            assignee = PartnerRole.PARTNER_2,
                            effortPoints = 1,
                            cadenceDays = 7,
                            nextDueEpochDay = task.nextDueEpochDay,
                            isQuietAfterBedtime = true,
                            houseFloor = HouseFloor.MAIN_FLOOR,
                            microSteps = "Corral play-kitchen food & dishes\nDrop stray toys into misc toy boxes\nClear coffee table & ottoman",
                            syncId = "seed-task-play-kitchen-reset"
                        )
                    )
                }

                "Clean server/PC dust filters, test UPS & check 3D printer safety" -> {
                    taskDao.softDeleteTaskById(task.id, nowMs)
                    splitReplacements.add(
                        HouseholdTaskEntity(
                            title = "Clean server & Sub-Main desktop PC dust filters",
                            description = "Clear dry Colorado dust from the basement Unraid server and both Sub-Main desktop PC intakes.",
                            category = TaskCategory.SYSTEM_MAINTENANCE,
                            systemId = task.systemId ?: serverRoomId,
                            assignee = PartnerRole.PARTNER_1,
                            effortPoints = 1,
                            cadenceDays = 90,
                            nextDueEpochDay = task.nextDueEpochDay,
                            auroraTip = "Dry Front Range dust clogs server and desktop mesh filters fast—a 10-minute blowout keeps fans quiet and cool.",
                            isQuietAfterBedtime = true,
                            houseFloor = HouseFloor.BASEMENT,
                            microSteps = "Pull & clean basement Unraid server front filter\nDust both Sub-Main desktop PC intake screens\nVerify steady airflow & fan temps",
                            syncId = "seed-task-server-pc-filters"
                        )
                    )
                    splitReplacements.add(
                        HouseholdTaskEntity(
                            title = "Test UPS battery & check 3D printer filter/smoke alarm",
                            description = "Run a UPS self-test, check the 3D printer HEPA/carbon filter & filament dryness, and test the basement room smoke detector.",
                            category = TaskCategory.SYSTEM_MAINTENANCE,
                            systemId = task.systemId ?: serverRoomId,
                            assignee = PartnerRole.PARTNER_1,
                            effortPoints = 1,
                            cadenceDays = 90,
                            nextDueEpochDay = task.nextDueEpochDay,
                            auroraTip = "Quick quarterly safety check keeps the basement server rack and 3D printer enclosure protected.",
                            isQuietAfterBedtime = true,
                            houseFloor = HouseFloor.BASEMENT,
                            microSteps = "Run UPS battery self-test & check load\nInspect 3D printer HEPA/carbon filter & wiring\nPress test button on room smoke detector",
                            syncId = "seed-task-ups-3dprinter-safety"
                        )
                    )
                }

                "Weekly meal plan & grocery run" -> {
                    taskDao.softDeleteTaskById(task.id, nowMs)
                    splitReplacements.add(
                        HouseholdTaskEntity(
                            title = "Pick 5 easy dinners & build grocery list",
                            description = "Choose 5 low-friction family dinners + toddler snacks and build the pickup or store list.",
                            category = TaskCategory.WEEKLY_CHORE,
                            assignee = PartnerRole.PARTNER_1,
                            effortPoints = 1,
                            cadenceDays = 7,
                            nextDueEpochDay = task.nextDueEpochDay,
                            isQuietAfterBedtime = true,
                            houseFloor = HouseFloor.MAIN_FLOOR,
                            microSteps = "Scan fridge & pantry for items to use up\nPick 5 easy dinners + toddler snacks\nBuild pickup cart or shopping list",
                            syncId = "seed-task-pick-dinners"
                        )
                    )
                    splitReplacements.add(
                        HouseholdTaskEntity(
                            title = "Weekly grocery pickup or store run",
                            description = "Complete the weekly grocery run or curbside pickup and unpack perishables.",
                            category = TaskCategory.WEEKLY_CHORE,
                            assignee = PartnerRole.PARTNER_1,
                            effortPoints = 2,
                            cadenceDays = 7,
                            nextDueEpochDay = task.nextDueEpochDay,
                            isQuietAfterBedtime = false,
                            houseFloor = HouseFloor.MAIN_FLOOR,
                            microSteps = "Grab reusable bags from car\nComplete grocery pickup or store run\nPut away cold & frozen items first",
                            syncId = "seed-task-grocery-run"
                        )
                    )
                }
            }
        }

        val toInsertSplits = splitReplacements.filter { it.title !in existingTitles }
        if (toInsertSplits.isNotEmpty()) {
            taskDao.insertTasks(toInsertSplits)
            existingTitles.addAll(toInsertSplits.map { it.title })
        }

        // 2. Add 5 ADHD blind-spot chores idempotently
        val adhdAdditions = listOf(
            HouseholdTaskEntity(
                title = "Doom pile & flat-surface basket sweep",
                description = "Sweep random clutter off the coffee table, dining table, and counters into a catch-all basket before it turns into a permanent pile.",
                category = TaskCategory.WEEKLY_CHORE,
                assignee = PartnerRole.UNASSIGNED,
                effortPoints = 1,
                cadenceDays = 3,
                nextDueEpochDay = today,
                auroraTip = "ADHD-friendly win: Use one basket so you only decide 'keep here or put away' instead of getting stuck sorting every receipt.",
                isQuietAfterBedtime = true,
                houseFloor = HouseFloor.MAIN_FLOOR,
                microSteps = "Grab a catch-all basket\nSweep coffee table, dining table & kitchen counter\nReturn obvious items & leave basket visible",
                syncId = "seed-task-doom-pile-sweep"
            ),
            HouseholdTaskEntity(
                title = "Cup, water bottle & car trash roundup",
                description = "Collect abandoned mugs, toddler cups, water bottles, and car wrappers from every floor and the vehicle.",
                category = TaskCategory.WEEKLY_CHORE,
                assignee = PartnerRole.UNASSIGNED,
                effortPoints = 1,
                cadenceDays = 3,
                nextDueEpochDay = today + 1,
                auroraTip = "Clears hidden cup clusters on Sub-Main desks, nightstands, and car cupholders in under 5 minutes.",
                isQuietAfterBedtime = true,
                houseFloor = HouseFloor.WHOLE_HOME,
                microSteps = "Grab mugs & bottles from Sub-Main desks\nCheck Main Floor couch, table & kitchen\nClear cups, wrappers & gear from the car",
                syncId = "seed-task-cup-bottle-roundup"
            ),
            HouseholdTaskEntity(
                title = "Evening launchpad reset (keys, bags, shoes)",
                description = "Stage keys, wallets, coats, shoes, and tomorrow's work/toddler bags by the front door so mornings run on autopilot.",
                category = TaskCategory.DAILY_CHORE,
                assignee = PartnerRole.UNASSIGNED,
                effortPoints = 1,
                cadenceDays = 1,
                nextDueEpochDay = today,
                auroraTip = "Eliminates morning scramble—everything needed to walk out the door lives in one visible spot.",
                isQuietAfterBedtime = true,
                houseFloor = HouseFloor.MAIN_FLOOR,
                isSurvivalEssential = true,
                microSteps = "Drop keys & wallets on front launchpad\nLine up shoes & coats in open closet\nStage tomorrow's work & toddler bags",
                syncId = "seed-task-evening-launchpad"
            ),
            HouseholdTaskEntity(
                title = "Med refills, supply stock & subscription audit",
                description = "Check prescriptions, restock household/pet/printer supplies before running out, and cancel unused subscriptions.",
                category = TaskCategory.WEEKLY_CHORE,
                assignee = PartnerRole.UNASSIGNED,
                effortPoints = 1,
                cadenceDays = 28,
                nextDueEpochDay = today + 5,
                auroraTip = "Monthly 10-minute admin check prevents last-minute med scrambles, surprise auto-renewals, and out-of-stock litter liners.",
                isQuietAfterBedtime = true,
                houseFloor = HouseFloor.WHOLE_HOME,
                isSurvivalEssential = true,
                microSteps = "Check prescription refill dates & order early\nVerify stock of litter liners, filters & soaps\nCancel any unused trials or subscriptions",
                syncId = "seed-task-med-supply-audit"
            ),
            HouseholdTaskEntity(
                title = "Craft room & 3D printer unfinished project reset",
                description = "Bin in-progress craft projects, clear failed 3D prints, and reset work surfaces so hobbies stay inviting.",
                category = TaskCategory.WEEKLY_CHORE,
                assignee = PartnerRole.UNASSIGNED,
                effortPoints = 1,
                cadenceDays = 14,
                nextDueEpochDay = today + 4,
                auroraTip = "No shame for paused projects—group active WIPs into bins so your craft table and printer bench stay usable.",
                isQuietAfterBedtime = true,
                houseFloor = HouseFloor.SUB_MAIN,
                microSteps = "Group active craft WIPs into project bins\nClear failed 3D prints & seal filament spools\nWipe craft table so next project starts clean",
                syncId = "seed-task-craft-3d-reset"
            )
        ).filter { it.title !in existingTitles }

        if (adhdAdditions.isNotEmpty()) {
            taskDao.insertTasks(adhdAdditions)
        }

        // 3. Backfill Low-Battery Survival Essential flags & micro-step checklists on remaining tasks
        val survivalTitles = setOf(
            "Cook family dinner & kitchen prep",
            "Morning dishwasher unload",
            "Quiet kitchen wipe-down & dishwasher load",
            "Toddler bath & bedtime routine",
            "Toddler lunch & snack prep",
            "Empty automatic litterbox drawer & top off litter",
            "Evening launchpad reset (keys, bags, shoes)",
            "Med refills, supply stock & subscription audit"
        )

        val microStepsBackfill = mapOf(
            "Quiet kitchen wipe-down & dishwasher load" to
                "Clear sink & load dirty dishes\nWipe counters & stove splash\nStart dishwasher (or set delay-start)",
            "Toddler bath & bedtime routine" to
                "Warm bath & pajamas\nBrush teeth & potty stop\nStory time & lights out",
            "Empty automatic litterbox drawer & top off litter" to
                "Pull & tie full waste drawer bag\nInsert fresh drawer liner\nTop off clumping litter to fill line",
            "Deep-clean automatic litterbox globe, sensors & carbon filter" to
                "Empty old litter & remove globe\nWash & dry globe completely\nWipe optical/pinch sensors & swap carbon filter",
            "Empty wood stove ash pan, clean glass & sweep hearth" to
                "Confirm stove & embers are fully cool\nScoop ashes into lidded metal bucket outdoors\nWipe cool glass & sweep hearth debris",
            "Bathrooms scrub & mirror wipe" to
                "Spray & scrub sinks and toilets\nWipe mirrors & faucets\nSwap hand towels & empty trash",
            "Weekly fridge purge & leftovers check" to
                "Toss expired leftovers & mystery containers\nWipe sticky shelves or produce drawers\nNote staples running low for grocery list",
            "Bed sheet swap & wash" to
                "Strip primary & toddler sheets\nStart wash cycle in basement\nPut fresh fitted sheet & pillowcases on",
            "Clean dishwasher bottom filter trap" to
                "Twist out bottom cylinder filter\nRinse mesh under warm water\nWipe door gasket & reinstall filter",
            "Test garage door safety sensors & lube rollers" to
                "Test auto-reverse with a 2x4 board\nWipe photo-eye sensor lenses\nSpray silicone lube on steel rollers & hinges",
            "Inspect washer hoses, under-sink valves & AC drain line" to
                "Check washer braided hoses for drips/bulges\nGently exercise under-sink shutoff valves\nPour vinegar down AC condensate drain line",
            "Clean bathroom exhaust fans & inspect tub/shower caulk" to
                "Pop off & vacuum exhaust fan grilles\nCheck tub & shower surround caulk for gaps\nNote any spots needing 100% silicone touch-up"
        )

        taskDao.getAllTasksOnce().forEach { task ->
            val shouldBeSurvival = task.title in survivalTitles
            val backfillSteps = if (task.microSteps.isBlank()) microStepsBackfill[task.title] else null
            if ((shouldBeSurvival && !task.isSurvivalEssential) || backfillSteps != null) {
                taskDao.updateTask(
                    task.copy(
                        isSurvivalEssential = task.isSurvivalEssential || shouldBeSurvival,
                        microSteps = backfillSteps ?: task.microSteps,
                        updatedAtMs = nowMs,
                        needsSync = true
                    )
                )
            }
        }
    }

    /**
     * Idempotently pre-populates the shared household Supply & Restock list with consumables
     * linked to existing Home Systems (Furnace, Water Softener, Litterbox, Wood Stove,
     * Server/3D Printer room, Dishwasher, Refrigerator, and daily household essentials).
     */
    suspend fun applySuppliesPackIfNeeded(database: HearthsteadDatabase) {
        val supplyDao = database.supplyItemDao()
        val systemDao = database.homeSystemDao()
        val existingNames = supplyDao.getAllSuppliesOnce().map { it.name.trim().lowercase() }.toMutableSet()
        val systems = systemDao.getAllSystemsOnce()

        fun findSystemId(vararg keywords: String): Long? {
            return systems.firstOrNull { sys ->
                val lower = sys.name.lowercase()
                keywords.any { kw -> lower.contains(kw) }
            }?.id
        }

        val furnaceId = findSystemId("furnace", "hvac")
        val softenerId = findSystemId("softener")
        val litterboxId = findSystemId("litterbox", "litter")
        val woodStoveId = findSystemId("wood", "stove")
        val serverRoomId = findSystemId("server", "3d printer")
        val dishwasherId = findSystemId("dishwasher")
        val fridgeId = findSystemId("refrigerator", "fridge")
        val nowMs = System.currentTimeMillis()

        val starterSupplies = listOf(
            SupplyItemEntity(
                name = "Furnace air filters (MERV-11)",
                category = SupplyCategory.HOME_SYSTEM,
                specOrSize = "Check slot size on basement return (e.g. 16x25x1 or 20x25x4)",
                quantityNote = "Keep 2 spares on utility shelf",
                systemId = furnaceId,
                needsRestock = false,
                syncId = "seed-supply-furnace-filters",
                updatedAtMs = nowMs,
                needsSync = true
            ),
            SupplyItemEntity(
                name = "Water softener salt pellets (40 lb bags)",
                category = SupplyCategory.HOME_SYSTEM,
                specOrSize = "High-purity evaporated salt pellets",
                quantityNote = "Keep 2 bags stacked by brine tank",
                systemId = softenerId,
                needsRestock = false,
                syncId = "seed-supply-softener-salt",
                updatedAtMs = nowMs,
                needsSync = true
            ),
            SupplyItemEntity(
                name = "Automatic litterbox waste drawer liners",
                category = SupplyCategory.PET,
                specOrSize = "10–13 gal heavy-duty clear drawer bags",
                quantityNote = "1 roll (~25 liners)",
                systemId = litterboxId,
                needsRestock = true,
                markedLowBy = PartnerRole.PARTNER_1,
                syncId = "seed-supply-litterbox-liners",
                updatedAtMs = nowMs,
                needsSync = true
            ),
            SupplyItemEntity(
                name = "Litterbox carbon filters & clumping litter",
                category = SupplyCategory.PET,
                specOrSize = "Low-dust unscented clumping clay + charcoal pads",
                quantityNote = "1 box litter + 2 carbon pads",
                systemId = litterboxId,
                needsRestock = false,
                syncId = "seed-supply-litterbox-carbon",
                updatedAtMs = nowMs,
                needsSync = true
            ),
            SupplyItemEntity(
                name = "Wood stove glass cleaner & firestarters",
                category = SupplyCategory.HOME_SYSTEM,
                specOrSize = "Ceramic glass cream cleaner + fatwood/wax starters",
                quantityNote = "Keep by sub-main hearth",
                systemId = woodStoveId,
                needsRestock = false,
                syncId = "seed-supply-wood-stove-cleaner",
                updatedAtMs = nowMs,
                needsSync = true
            ),
            SupplyItemEntity(
                name = "3D printer HEPA/carbon filter & silica desiccant",
                category = SupplyCategory.WORKSHOP_3D,
                specOrSize = "Replacement enclosure filter + rechargeable silica packs",
                quantityNote = "1 filter pack + dry-box beads",
                systemId = serverRoomId,
                needsRestock = false,
                syncId = "seed-supply-3d-printer-filter",
                updatedAtMs = nowMs,
                needsSync = true
            ),
            SupplyItemEntity(
                name = "Compressed air / PC dust wipes",
                category = SupplyCategory.WORKSHOP_3D,
                specOrSize = "Electric duster or canned air + isopropyl 90% wipes",
                quantityNote = "For sub-main PCs & basement rack",
                systemId = serverRoomId,
                needsRestock = false,
                syncId = "seed-supply-pc-duster",
                updatedAtMs = nowMs,
                needsSync = true
            ),
            SupplyItemEntity(
                name = "Dishwasher pods & rinse aid",
                category = SupplyCategory.KITCHEN,
                specOrSize = "Unscented detergent packs + liquid rinse aid",
                quantityNote = "1 tub + 1 rinse bottle",
                systemId = dishwasherId,
                needsRestock = false,
                syncId = "seed-supply-dishwasher-pods",
                updatedAtMs = nowMs,
                needsSync = true
            ),
            SupplyItemEntity(
                name = "Refrigerator water filter",
                category = SupplyCategory.HOME_SYSTEM,
                specOrSize = "Match model sticker inside fridge door",
                quantityNote = "Swap every 6 months",
                systemId = fridgeId,
                needsRestock = false,
                syncId = "seed-supply-fridge-filter",
                updatedAtMs = nowMs,
                needsSync = true
            ),
            SupplyItemEntity(
                name = "Laundry detergent & dryer sheets",
                category = SupplyCategory.CLEANING,
                specOrSize = "Free & Clear HE liquid + wool dryer balls",
                quantityNote = "Keep spare jug in basement utility room",
                systemId = null,
                needsRestock = false,
                syncId = "seed-supply-laundry-detergent",
                updatedAtMs = nowMs,
                needsSync = true
            ),
            SupplyItemEntity(
                name = "Daily prescriptions & family vitamins",
                category = SupplyCategory.MEDS_CARE,
                specOrSize = "Refill 7 days before bottle runs empty",
                quantityNote = "Check during monthly med & supply audit",
                systemId = null,
                needsRestock = false,
                syncId = "seed-supply-meds-vitamins",
                updatedAtMs = nowMs,
                needsSync = true
            ),
            SupplyItemEntity(
                name = "AA / AAA & 9V smoke detector batteries",
                category = SupplyCategory.OTHER,
                specOrSize = "Alkaline multipack + 9V for alarms",
                quantityNote = "Check at daylight saving time",
                systemId = null,
                needsRestock = false,
                syncId = "seed-supply-batteries",
                updatedAtMs = nowMs,
                needsSync = true
            )
        ).filter { it.name.trim().lowercase() !in existingNames }

        if (starterSupplies.isNotEmpty()) {
            supplyDao.insertSupplies(starterSupplies)
        }
    }
}
