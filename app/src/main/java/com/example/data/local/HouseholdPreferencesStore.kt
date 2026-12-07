package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.HouseholdPreferences
import com.example.data.model.PartnerRole
import com.example.data.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.householdDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "hearthstead_preferences"
)

class HouseholdPreferencesStore(private val context: Context) {

    private object Keys {
        val PARTNER_1_NAME = stringPreferencesKey("partner_1_name")
        val PARTNER_2_NAME = stringPreferencesKey("partner_2_name")
        val CHILD_NAME = stringPreferencesKey("child_name")
        val ACTIVE_PARTNER = stringPreferencesKey("active_partner")
        val TODDLER_NAME = stringPreferencesKey("toddler_name")
        val WEEKLY_STAR_GOAL = intPreferencesKey("weekly_star_goal")
        val WEEKLY_REWARD_TITLE = stringPreferencesKey("weekly_reward_title")
        val YOUNG_CHILD_HELPER_ENABLED = booleanPreferencesKey("young_child_helper_enabled")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SERVER_URL = stringPreferencesKey("server_url")
        val USER_API_KEY = stringPreferencesKey("user_api_key")
        val AUTHENTICATED_ROLE = stringPreferencesKey("authenticated_role")
        val AUTHENTICATED_USERNAME = stringPreferencesKey("authenticated_username")
        val LAST_SYNCED_REVISION = longPreferencesKey("last_synced_revision")
        val LAST_SYNCED_CATALOG_EPOCH = longPreferencesKey("last_synced_catalog_epoch")
        val LAST_SYNCED_AT_MS = longPreferencesKey("last_synced_at_ms")
        val SETTINGS_UPDATED_AT_MS = longPreferencesKey("settings_updated_at_ms")

        val MISSION_VIEJO_PACK_APPLIED = booleanPreferencesKey("mission_viejo_pack_applied")
        val QUIET_PARTNER2_PACK_APPLIED = booleanPreferencesKey("quiet_partner2_pack_applied")
        val JOSHUA_CADY_PACK_APPLIED = booleanPreferencesKey("joshua_cady_pack_applied")
        val CHORE_DIVISION_PACK_APPLIED = booleanPreferencesKey("chore_division_pack_applied")
        val EXPANDED_CATALOG_PACK_APPLIED = booleanPreferencesKey("expanded_catalog_pack_applied")
        val HOUSE_LAYOUT_PACK_APPLIED = booleanPreferencesKey("house_layout_pack_applied")
        val ADHD_HOUSEHOLD_PACK_APPLIED = booleanPreferencesKey("adhd_household_pack_applied")
        val SUPPLIES_PACK_APPLIED = booleanPreferencesKey("supplies_pack_applied")

        val REMINDERS_ENABLED = booleanPreferencesKey("reminders_enabled")
        val MORNING_NUDGE_ENABLED = booleanPreferencesKey("morning_nudge_enabled")
        val EVENING_LAUNCHPAD_NUDGE_ENABLED = booleanPreferencesKey("evening_launchpad_nudge_enabled")
        val SAFETY_ALERT_NUDGE_ENABLED = booleanPreferencesKey("safety_alert_nudge_enabled")
        val LAST_MORNING_NUDGE_DAY = longPreferencesKey("last_morning_nudge_day")
        val LAST_EVENING_NUDGE_DAY = longPreferencesKey("last_evening_nudge_day")
        val LAST_SAFETY_NUDGE_DAY = longPreferencesKey("last_safety_nudge_day")
    }

    val preferencesFlow: Flow<HouseholdPreferences> = context.householdDataStore.data.map { prefs ->
        HouseholdPreferences(
            partner1Name = prefs[Keys.PARTNER_1_NAME] ?: "Partner 1",
            partner2Name = prefs[Keys.PARTNER_2_NAME] ?: "Partner 2",
            childName = prefs[Keys.CHILD_NAME] ?: "Child",
            activePartner = prefs[Keys.ACTIVE_PARTNER]
                ?.let { runCatching { PartnerRole.valueOf(it) }.getOrNull() }
                ?: PartnerRole.PARTNER_1,
            toddlerName = prefs[Keys.TODDLER_NAME] ?: "Little Helper",
            weeklyStarGoal = (prefs[Keys.WEEKLY_STAR_GOAL] ?: 10).coerceIn(3, 30),
            weeklyRewardTitle = prefs[Keys.WEEKLY_REWARD_TITLE] ?: "Park & Ice Cream Outing",
            youngChildHelperEnabled = prefs[Keys.YOUNG_CHILD_HELPER_ENABLED] ?: true,
            themeMode = prefs[Keys.THEME_MODE]
                ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
                ?: ThemeMode.SYSTEM,
            serverUrl = prefs[Keys.SERVER_URL] ?: "",
            userApiKey = prefs[Keys.USER_API_KEY] ?: "",
            authenticatedRole = prefs[Keys.AUTHENTICATED_ROLE]
                ?.let { runCatching { PartnerRole.valueOf(it) }.getOrNull() },
            authenticatedUsername = prefs[Keys.AUTHENTICATED_USERNAME] ?: "",
            lastSyncedRevision = prefs[Keys.LAST_SYNCED_REVISION] ?: 0L,
            lastSyncedCatalogEpoch = prefs[Keys.LAST_SYNCED_CATALOG_EPOCH] ?: 0L,
            lastSyncedAtMs = prefs[Keys.LAST_SYNCED_AT_MS] ?: 0L,
            settingsUpdatedAtMs = prefs[Keys.SETTINGS_UPDATED_AT_MS] ?: 0L,
            remindersEnabled = prefs[Keys.REMINDERS_ENABLED] ?: false,
            morningNudgeEnabled = prefs[Keys.MORNING_NUDGE_ENABLED] ?: true,
            eveningLaunchpadNudgeEnabled = prefs[Keys.EVENING_LAUNCHPAD_NUDGE_ENABLED] ?: true,
            safetyAlertNudgeEnabled = prefs[Keys.SAFETY_ALERT_NUDGE_ENABLED] ?: true
        )
    }

    suspend fun getPreferencesOnce(): HouseholdPreferences = preferencesFlow.first()

    suspend fun setActivePartner(partner: PartnerRole) {
        context.householdDataStore.edit { prefs ->
            prefs[Keys.ACTIVE_PARTNER] = partner.name
        }
    }

    suspend fun updateHouseholdSettings(
        partner1Name: String,
        partner2Name: String,
        childName: String,
        toddlerName: String,
        weeklyStarGoal: Int,
        weeklyRewardTitle: String,
        youngChildHelperEnabled: Boolean,
        themeMode: ThemeMode
    ) {
        context.householdDataStore.edit { prefs ->
            prefs[Keys.PARTNER_1_NAME] = partner1Name.trim().ifBlank { "Partner 1" }
            prefs[Keys.PARTNER_2_NAME] = partner2Name.trim().ifBlank { "Partner 2" }
            prefs[Keys.CHILD_NAME] = childName.trim().ifBlank { "Child" }
            prefs[Keys.TODDLER_NAME] = toddlerName.trim().ifBlank { "Little Helper" }
            prefs[Keys.WEEKLY_STAR_GOAL] = weeklyStarGoal.coerceIn(3, 30)
            prefs[Keys.WEEKLY_REWARD_TITLE] = weeklyRewardTitle.trim().ifBlank { "Park & Ice Cream Outing" }
            prefs[Keys.YOUNG_CHILD_HELPER_ENABLED] = youngChildHelperEnabled
            prefs[Keys.THEME_MODE] = themeMode.name
            prefs[Keys.SETTINGS_UPDATED_AT_MS] = System.currentTimeMillis()
        }
    }

    suspend fun saveServerConnection(
        serverUrl: String,
        userApiKey: String,
        authenticatedRole: PartnerRole,
        authenticatedUsername: String
    ) {
        context.householdDataStore.edit { prefs ->
            prefs[Keys.SERVER_URL] = serverUrl.trim().trimEnd('/')
            prefs[Keys.USER_API_KEY] = userApiKey.trim()
            prefs[Keys.AUTHENTICATED_ROLE] = authenticatedRole.name
            prefs[Keys.AUTHENTICATED_USERNAME] = authenticatedUsername.trim()
            prefs[Keys.ACTIVE_PARTNER] = authenticatedRole.name
            prefs[Keys.LAST_SYNCED_REVISION] = 0L
            prefs[Keys.LAST_SYNCED_CATALOG_EPOCH] = 0L
        }
    }

    suspend fun applyRemoteHouseholdDirectory(
        authenticatedUsername: String,
        authenticatedRole: PartnerRole,
        partner1Name: String,
        partner2Name: String,
        childName: String,
        toddlerName: String,
        weeklyStarGoal: Int,
        weeklyRewardTitle: String,
        youngChildHelperEnabled: Boolean,
        remoteSettingsUpdatedAtMs: Long,
        serverRevision: Long,
        catalogEpoch: Long = 1L
    ) {
        context.householdDataStore.edit { prefs ->
            prefs[Keys.AUTHENTICATED_USERNAME] = authenticatedUsername.trim()
            prefs[Keys.AUTHENTICATED_ROLE] = authenticatedRole.name
            prefs[Keys.ACTIVE_PARTNER] = authenticatedRole.name
            prefs[Keys.PARTNER_1_NAME] = partner1Name.trim().ifBlank { "Partner 1" }
            prefs[Keys.PARTNER_2_NAME] = partner2Name.trim().ifBlank { "Partner 2" }
            prefs[Keys.CHILD_NAME] = childName.trim().ifBlank { "Child" }

            val localSettingsTs = prefs[Keys.SETTINGS_UPDATED_AT_MS] ?: 0L
            if (remoteSettingsUpdatedAtMs >= localSettingsTs) {
                prefs[Keys.TODDLER_NAME] = toddlerName.trim().ifBlank { "Little Helper" }
                prefs[Keys.WEEKLY_STAR_GOAL] = weeklyStarGoal.coerceIn(3, 30)
                prefs[Keys.WEEKLY_REWARD_TITLE] = weeklyRewardTitle.trim().ifBlank { "Park & Ice Cream Outing" }
                prefs[Keys.YOUNG_CHILD_HELPER_ENABLED] = youngChildHelperEnabled
                prefs[Keys.SETTINGS_UPDATED_AT_MS] = remoteSettingsUpdatedAtMs
            }

            prefs[Keys.LAST_SYNCED_REVISION] = serverRevision
            prefs[Keys.LAST_SYNCED_CATALOG_EPOCH] = catalogEpoch
            prefs[Keys.LAST_SYNCED_AT_MS] = System.currentTimeMillis()
        }
    }

    suspend fun disconnectServer() {
        context.householdDataStore.edit { prefs ->
            prefs.remove(Keys.SERVER_URL)
            prefs.remove(Keys.USER_API_KEY)
            prefs.remove(Keys.AUTHENTICATED_ROLE)
            prefs.remove(Keys.AUTHENTICATED_USERNAME)
            prefs[Keys.LAST_SYNCED_REVISION] = 0L
            prefs[Keys.LAST_SYNCED_CATALOG_EPOCH] = 0L
            prefs[Keys.LAST_SYNCED_AT_MS] = 0L
        }
    }

    suspend fun markAllLocalPacksApplied() {
        context.householdDataStore.edit { prefs ->
            prefs[Keys.MISSION_VIEJO_PACK_APPLIED] = true
            prefs[Keys.QUIET_PARTNER2_PACK_APPLIED] = true
            prefs[Keys.JOSHUA_CADY_PACK_APPLIED] = true
            prefs[Keys.CHORE_DIVISION_PACK_APPLIED] = true
            prefs[Keys.EXPANDED_CATALOG_PACK_APPLIED] = true
            prefs[Keys.HOUSE_LAYOUT_PACK_APPLIED] = true
            prefs[Keys.ADHD_HOUSEHOLD_PACK_APPLIED] = true
            prefs[Keys.SUPPLIES_PACK_APPLIED] = true
        }
    }

    suspend fun isMissionViejoPackApplied(): Boolean {
        return context.householdDataStore.data.first()[Keys.MISSION_VIEJO_PACK_APPLIED] ?: false
    }

    suspend fun markMissionViejoPackApplied() {
        context.householdDataStore.edit { prefs ->
            prefs[Keys.MISSION_VIEJO_PACK_APPLIED] = true
        }
    }

    suspend fun isQuietPartner2PackApplied(): Boolean {
        return context.householdDataStore.data.first()[Keys.QUIET_PARTNER2_PACK_APPLIED] ?: false
    }

    suspend fun markQuietPartner2PackApplied() {
        context.householdDataStore.edit { prefs ->
            prefs[Keys.QUIET_PARTNER2_PACK_APPLIED] = true
        }
    }

    suspend fun isJoshuaCadyPackApplied(): Boolean {
        return context.householdDataStore.data.first()[Keys.JOSHUA_CADY_PACK_APPLIED] ?: false
    }

    suspend fun markJoshuaCadyPackApplied() {
        context.householdDataStore.edit { prefs ->
            prefs[Keys.JOSHUA_CADY_PACK_APPLIED] = true
        }
    }

    suspend fun isChoreDivisionPackApplied(): Boolean {
        return context.householdDataStore.data.first()[Keys.CHORE_DIVISION_PACK_APPLIED] ?: false
    }

    suspend fun markChoreDivisionPackApplied() {
        context.householdDataStore.edit { prefs ->
            prefs[Keys.CHORE_DIVISION_PACK_APPLIED] = true
        }
    }

    suspend fun isExpandedCatalogPackApplied(): Boolean {
        return context.householdDataStore.data.first()[Keys.EXPANDED_CATALOG_PACK_APPLIED] ?: false
    }

    suspend fun markExpandedCatalogPackApplied() {
        context.householdDataStore.edit { prefs ->
            prefs[Keys.EXPANDED_CATALOG_PACK_APPLIED] = true
        }
    }

    suspend fun isHouseLayoutPackApplied(): Boolean {
        return context.householdDataStore.data.first()[Keys.HOUSE_LAYOUT_PACK_APPLIED] ?: false
    }

    suspend fun markHouseLayoutPackApplied() {
        context.householdDataStore.edit { prefs ->
            prefs[Keys.HOUSE_LAYOUT_PACK_APPLIED] = true
        }
    }

    suspend fun isAdhdHouseholdPackApplied(): Boolean {
        return context.householdDataStore.data.first()[Keys.ADHD_HOUSEHOLD_PACK_APPLIED] ?: false
    }

    suspend fun markAdhdHouseholdPackApplied() {
        context.householdDataStore.edit { prefs ->
            prefs[Keys.ADHD_HOUSEHOLD_PACK_APPLIED] = true
        }
    }

    suspend fun isSuppliesPackApplied(): Boolean {
        return context.householdDataStore.data.first()[Keys.SUPPLIES_PACK_APPLIED] ?: false
    }

    suspend fun markSuppliesPackApplied() {
        context.householdDataStore.edit { prefs ->
            prefs[Keys.SUPPLIES_PACK_APPLIED] = true
        }
    }

    suspend fun updateReminderSettings(
        remindersEnabled: Boolean,
        morningNudgeEnabled: Boolean,
        eveningLaunchpadNudgeEnabled: Boolean,
        safetyAlertNudgeEnabled: Boolean
    ) {
        context.householdDataStore.edit { prefs ->
            prefs[Keys.REMINDERS_ENABLED] = remindersEnabled
            prefs[Keys.MORNING_NUDGE_ENABLED] = morningNudgeEnabled
            prefs[Keys.EVENING_LAUNCHPAD_NUDGE_ENABLED] = eveningLaunchpadNudgeEnabled
            prefs[Keys.SAFETY_ALERT_NUDGE_ENABLED] = safetyAlertNudgeEnabled
        }
    }

    suspend fun getLastNotifiedEpochDay(slot: String): Long {
        val prefs = context.householdDataStore.data.first()
        return when (slot) {
            "morning" -> prefs[Keys.LAST_MORNING_NUDGE_DAY] ?: 0L
            "evening" -> prefs[Keys.LAST_EVENING_NUDGE_DAY] ?: 0L
            "safety" -> prefs[Keys.LAST_SAFETY_NUDGE_DAY] ?: 0L
            else -> 0L
        }
    }

    suspend fun markNotifiedEpochDay(slot: String, epochDay: Long) {
        context.householdDataStore.edit { prefs ->
            when (slot) {
                "morning" -> prefs[Keys.LAST_MORNING_NUDGE_DAY] = epochDay
                "evening" -> prefs[Keys.LAST_EVENING_NUDGE_DAY] = epochDay
                "safety" -> prefs[Keys.LAST_SAFETY_NUDGE_DAY] = epochDay
            }
        }
    }
}
