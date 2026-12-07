package com.example.reminders

import com.example.data.model.HouseholdPreferences
import com.example.data.model.HouseholdTaskEntity
import com.example.data.model.TaskCategory

data class ReminderNotificationPayload(
    val slotKey: String,
    val notificationId: Int,
    val title: String,
    val body: String
)

/**
 * Pure, testable scheduling policy for Hearthstead's gentle reminders.
 * Strictly honors the household's 7:00 PM bedtime quiet hours (silenced 19:00–06:59)
 * and ensures each reminder slot fires at most once per calendar day.
 */
object GentleReminderEvaluator {
    const val SLOT_MORNING = "morning_kickoff"
    const val SLOT_EVENING = "evening_launchpad"
    const val SLOT_SAFETY = "safety_system"

    fun evaluateReminder(
        hourOfDay: Int,
        todayEpochDay: Long,
        preferences: HouseholdPreferences,
        tasks: List<HouseholdTaskEntity>,
        lastNotifiedDayBySlot: Map<String, Long>
    ): ReminderNotificationPayload? {
        if (!preferences.remindersEnabled) return null
        // Strictly silent during bedtime / overnight quiet hours (7:00 PM – 6:59 AM)
        if (hourOfDay >= 19 || hourOfDay < 7) return null

        val activeTasks = tasks.filter { it.deletedAtMs == null }

        // 1. Critical safety / home system maintenance due or overdue (mid-day window 10 AM – 4 PM)
        if (preferences.safetyAlertNudgeEnabled &&
            hourOfDay in 10..16 &&
            lastNotifiedDayBySlot[SLOT_SAFETY] != todayEpochDay
        ) {
            val dueSystemTasks = activeTasks
                .filter { it.category == TaskCategory.SYSTEM_MAINTENANCE && it.nextDueEpochDay <= todayEpochDay }
                .sortedBy { it.nextDueEpochDay }
            if (dueSystemTasks.isNotEmpty()) {
                val first = dueSystemTasks.first()
                val extra = if (dueSystemTasks.size > 1) " (+${dueSystemTasks.size - 1} more)" else ""
                return ReminderNotificationPayload(
                    slotKey = SLOT_SAFETY,
                    notificationId = 4103,
                    title = "Home System Check Due",
                    body = "${first.title}$extra — tap to check off or push to tomorrow."
                )
            }
        }

        // 2. Morning Kickoff (8 AM – 10 AM)
        if (preferences.morningNudgeEnabled &&
            hourOfDay in 8..10 &&
            lastNotifiedDayBySlot[SLOT_MORNING] != todayEpochDay
        ) {
            val dueToday = activeTasks
                .filter { it.category != TaskCategory.SEASONAL_AURORA && it.nextDueEpochDay <= todayEpochDay }
                .sortedWith(
                    compareBy<HouseholdTaskEntity> { it.nextDueEpochDay }
                        .thenByDescending { it.isSurvivalEssential }
                        .thenBy { it.effortPoints }
                )
            if (dueToday.isNotEmpty()) {
                val first = dueToday.first()
                return ReminderNotificationPayload(
                    slotKey = SLOT_MORNING,
                    notificationId = 4101,
                    title = "Gentle Morning Focus",
                    body = "Start with just one: ${first.title} (${dueToday.size} on today's list)."
                )
            }
        }

        // 3. Evening Launchpad Nudge (5 PM – 6:59 PM, safely before 7 PM quiet hours)
        if (preferences.eveningLaunchpadNudgeEnabled &&
            hourOfDay in 17..18 &&
            lastNotifiedDayBySlot[SLOT_EVENING] != todayEpochDay
        ) {
            val launchpad = activeTasks.firstOrNull {
                it.title.contains("launchpad", ignoreCase = true) && it.nextDueEpochDay <= todayEpochDay
            }
            val body = if (launchpad != null) {
                "Quick 5-min reset before 7 PM quiet hours: ${launchpad.title}."
            } else {
                "Stage keys, bags, and shoes before 7 PM quiet hours so tomorrow morning runs smoothly."
            }
            return ReminderNotificationPayload(
                slotKey = SLOT_EVENING,
                notificationId = 4102,
                title = "Pre-Bedtime Launchpad Reset",
                body = body
            )
        }

        return null
    }
}
