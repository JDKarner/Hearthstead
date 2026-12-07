package com.example

import com.example.data.model.HouseholdPreferences
import com.example.data.model.HouseholdTaskEntity
import com.example.data.model.PartnerRole
import com.example.data.model.TaskCategory
import com.example.data.model.TaskCompletionEventEntity
import com.example.ui.viewmodel.WorkloadBalanceCalculator
import com.example.util.DateUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkloadBalanceTest {

    private val prefs = HouseholdPreferences(
        partner1Name = "Jordan",
        partner2Name = "Taylor"
    )

    @Test
    fun calculatesBalancedWorkloadWhenPointsWithinTwo() {
        val today = 20_000L
        val completions = listOf(
            TaskCompletionEventEntity(
                taskId = 1,
                taskTitle = "Flush water heater",
                completedBy = PartnerRole.PARTNER_1,
                effortPoints = 3,
                completedEpochDay = today,
                previousDueEpochDay = today,
                previousLastCompletedEpochDay = null,
                previousSeasonalDone = false
            ),
            TaskCompletionEventEntity(
                taskId = 2,
                taskTitle = "Grocery run",
                completedBy = PartnerRole.PARTNER_2,
                effortPoints = 3,
                completedEpochDay = today,
                previousDueEpochDay = today,
                previousLastCompletedEpochDay = null,
                previousSeasonalDone = false
            )
        )
        val tasks = listOf(
            HouseholdTaskEntity(
                id = 3,
                title = "Water softener salt",
                category = TaskCategory.SYSTEM_MAINTENANCE,
                assignee = PartnerRole.UNASSIGNED,
                effortPoints = 2,
                cadenceDays = 30,
                nextDueEpochDay = today + 1
            )
        )

        val result = WorkloadBalanceCalculator.calculate(completions, tasks, prefs, today)

        assertTrue(result.isBalanced)
        assertEquals(3, result.partner1CompletedPts)
        assertEquals(3, result.partner2CompletedPts)
        assertEquals(2, result.unassignedUpcomingPts)
        assertEquals(0.5f, result.partner1Share, 0.001f)
        assertEquals("Well-balanced week", result.statusHeadline)
    }

    @Test
    fun detectsImbalanceWhenOnePartnerCarriesHeavyLoad() {
        val today = 20_000L
        val completions = listOf(
            TaskCompletionEventEntity(
                taskId = 1,
                taskTitle = "Clean gutters",
                completedBy = PartnerRole.PARTNER_1,
                effortPoints = 3,
                completedEpochDay = today,
                previousDueEpochDay = today,
                previousLastCompletedEpochDay = null,
                previousSeasonalDone = false
            )
        )
        val tasks = listOf(
            HouseholdTaskEntity(
                id = 2,
                title = "Sprinkler blowout",
                category = TaskCategory.SEASONAL_AURORA,
                assignee = PartnerRole.PARTNER_1,
                effortPoints = 3,
                cadenceDays = 365,
                nextDueEpochDay = today + 2
            ),
            HouseholdTaskEntity(
                id = 3,
                title = "Radon gauge check",
                category = TaskCategory.SYSTEM_MAINTENANCE,
                assignee = PartnerRole.PARTNER_2,
                effortPoints = 1,
                cadenceDays = 30,
                nextDueEpochDay = today
            )
        )

        val result = WorkloadBalanceCalculator.calculate(completions, tasks, prefs, today)

        assertFalse(result.isBalanced)
        assertTrue(result.statusHeadline.contains("Jordan"))
        assertTrue(result.statusHeadline.contains("+5"))
        assertTrue(result.coachingHint.contains("Taylor"))
    }

    @Test
    fun dateAndCurrencyHelpersFormatCleanly() {
        val today = 20_000L
        assertEquals("2d overdue", DateUtils.formatDueLabel(today - 2, today))
        assertEquals("Due today", DateUtils.formatDueLabel(today, today))
        assertEquals("Due tomorrow", DateUtils.formatDueLabel(today + 1, today))
        assertEquals("In 5d", DateUtils.formatDueLabel(today + 5, today))
        assertEquals("DIY / \$0", DateUtils.formatCurrency(0))
        assertEquals("\$45", DateUtils.formatCurrency(4500))
        assertEquals("\$18.50", DateUtils.formatCurrency(1850))
    }
}
