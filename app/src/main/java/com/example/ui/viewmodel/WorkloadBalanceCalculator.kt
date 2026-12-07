package com.example.ui.viewmodel

import com.example.data.model.HouseholdPreferences
import com.example.data.model.HouseholdTaskEntity
import com.example.data.model.PartnerRole
import com.example.data.model.TaskCompletionEventEntity
import kotlin.math.abs

data class WeeklyWorkloadBalance(
    val partner1CompletedPts: Int,
    val partner2CompletedPts: Int,
    val partner1AssignedUpcomingPts: Int,
    val partner2AssignedUpcomingPts: Int,
    val unassignedUpcomingPts: Int,
    val partner1Share: Float,
    val statusHeadline: String,
    val coachingHint: String,
    val isBalanced: Boolean
)

object WorkloadBalanceCalculator {

    fun calculate(
        completionsLast7Days: List<TaskCompletionEventEntity>,
        allTasks: List<HouseholdTaskEntity>,
        preferences: HouseholdPreferences,
        todayEpochDay: Long
    ): WeeklyWorkloadBalance {
        val p1Done = completionsLast7Days
            .filter { it.completedBy == PartnerRole.PARTNER_1 }
            .sumOf { it.effortPoints }
        val p2Done = completionsLast7Days
            .filter { it.completedBy == PartnerRole.PARTNER_2 }
            .sumOf { it.effortPoints }

        val dueWindowEnd = todayEpochDay + 6L
        val upcomingTasks = allTasks.filter { it.nextDueEpochDay <= dueWindowEnd && !it.isSeasonalDoneThisCycle }

        val p1Upcoming = upcomingTasks
            .filter { it.assignee == PartnerRole.PARTNER_1 }
            .sumOf { it.effortPoints }
        val p2Upcoming = upcomingTasks
            .filter { it.assignee == PartnerRole.PARTNER_2 }
            .sumOf { it.effortPoints }
        val openUpcoming = upcomingTasks
            .filter { it.assignee == PartnerRole.UNASSIGNED }
            .sumOf { it.effortPoints }

        val p1Total = p1Done + p1Upcoming
        val p2Total = p2Done + p2Upcoming
        val combinedTotal = p1Total + p2Total

        val p1Share = if (combinedTotal == 0) 0.5f else p1Total.toFloat() / combinedTotal.toFloat()
        val p1Name = preferences.displayNameFor(PartnerRole.PARTNER_1)
        val p2Name = preferences.displayNameFor(PartnerRole.PARTNER_2)
        val delta = abs(p1Total - p2Total)

        val (headline, hint, balanced) = when {
            combinedTotal == 0 -> Triple(
                "Fresh week ahead",
                "Assign or claim a few chores to track your weekly balance together.",
                true
            )
            delta <= 2 -> Triple(
                "Well-balanced week",
                if (openUpcoming > 0) "$openUpcoming open effort pts ready for whoever has a spare moment."
                else "You two are splitting the home load evenly right now.",
                true
            )
            p1Total > p2Total -> Triple(
                "$p1Name is carrying +$delta pts",
                "$p2Name can tap an open or assigned chore to even things out.",
                false
            )
            else -> Triple(
                "$p2Name is carrying +$delta pts",
                "$p1Name can tap an open or assigned chore to even things out.",
                false
            )
        }

        return WeeklyWorkloadBalance(
            partner1CompletedPts = p1Done,
            partner2CompletedPts = p2Done,
            partner1AssignedUpcomingPts = p1Upcoming,
            partner2AssignedUpcomingPts = p2Upcoming,
            unassignedUpcomingPts = openUpcoming,
            partner1Share = p1Share,
            statusHeadline = headline,
            coachingHint = hint,
            isBalanced = balanced
        )
    }
}
