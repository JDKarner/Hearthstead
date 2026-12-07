package com.example.data.model

enum class PartnerRole(val label: String) {
    PARTNER_1("Partner 1"),
    PARTNER_2("Partner 2"),
    CHILD("Child"),
    UNASSIGNED("Open")
}

enum class TaskCategory(val displayName: String) {
    DAILY_CHORE("Daily Chore"),
    WEEKLY_CHORE("Weekly Chore"),
    SYSTEM_MAINTENANCE("Home System"),
    SEASONAL_AURORA("Aurora Seasonal")
}

enum class ColoradoSeason(
    val displayName: String,
    val subtitle: String
) {
    SPRING("Spring", "Thaw, clay drainage & hail prep"),
    SUMMER("Summer", "High UV, AC load & yard safety"),
    FALL("Fall", "Freeze prep, sprinklers & furnace"),
    WINTER("Winter", "Snow vents, dry air & detectors")
}

enum class SystemCondition(val badgeLabel: String) {
    NEW("New"),
    REFRESHED("Refreshed"),
    AGING_WATCH("Aging Watch")
}

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Sandstone Light"),
    DARK("Timber Dark")
}

enum class HouseFloor(
    val label: String,
    val shortLabel: String,
    val roomsHint: String
) {
    TOP_FLOOR("Top Floor", "Top", "Bedrooms, linen closet & full bath"),
    MAIN_FLOOR("Main Floor", "Main", "Family room, coat closet, dining & kitchen"),
    SUB_MAIN("Sub-Main", "Sub-Main", "Litterbox, wood stove, desks, craft & shower bath"),
    BASEMENT("Basement", "Basement", "Utility room, server rack & 3D printer room"),
    EXTERIOR_GARAGE("Exterior & Garage", "Exterior", "Garage door, yard, snow & exterior"),
    WHOLE_HOME("Whole Home", "All Floors", "Multi-level or general household")
}

enum class SupplyCategory(val label: String) {
    HOME_SYSTEM("Home System"),
    CLEANING("Cleaning"),
    KITCHEN("Kitchen"),
    PET("Pet"),
    MEDS_CARE("Meds & Care"),
    WORKSHOP_3D("Workshop / 3D"),
    OTHER("Other")
}

data class HouseholdPreferences(
    val partner1Name: String = "Partner 1",
    val partner2Name: String = "Partner 2",
    val childName: String = "Child",
    val activePartner: PartnerRole = PartnerRole.PARTNER_1,
    val toddlerName: String = "Little Helper",
    val weeklyStarGoal: Int = 10,
    val weeklyRewardTitle: String = "Park & Ice Cream Outing",
    val youngChildHelperEnabled: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val serverUrl: String = "",
    val userApiKey: String = "",
    val authenticatedRole: PartnerRole? = null,
    val authenticatedUsername: String = "",
    val lastSyncedRevision: Long = 0L,
    val lastSyncedCatalogEpoch: Long = 0L,
    val lastSyncedAtMs: Long = 0L,
    val settingsUpdatedAtMs: Long = 0L,
    val remindersEnabled: Boolean = false,
    val morningNudgeEnabled: Boolean = true,
    val eveningLaunchpadNudgeEnabled: Boolean = true,
    val safetyAlertNudgeEnabled: Boolean = true
) {
    val isServerConnected: Boolean
        get() = serverUrl.isNotBlank() && userApiKey.isNotBlank() && authenticatedRole != null

    val effectiveRole: PartnerRole
        get() = authenticatedRole ?: activePartner

    val showToddlerHelperTab: Boolean
        get() = youngChildHelperEnabled && effectiveRole != PartnerRole.CHILD

    fun displayNameFor(role: PartnerRole): String = when (role) {
        PartnerRole.PARTNER_1 -> partner1Name.ifBlank { "Partner 1" }
        PartnerRole.PARTNER_2 -> partner2Name.ifBlank { "Partner 2" }
        PartnerRole.CHILD -> childName.ifBlank { toddlerName.ifBlank { "Child" } }
        PartnerRole.UNASSIGNED -> "Open to claim"
    }

    fun otherPartnerOf(role: PartnerRole): PartnerRole = when (role) {
        PartnerRole.PARTNER_1 -> PartnerRole.PARTNER_2
        PartnerRole.PARTNER_2 -> PartnerRole.PARTNER_1
        else -> PartnerRole.PARTNER_1
    }
}
