package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.local.HearthsteadDatabase
import com.example.data.local.HouseholdPreferencesStore
import com.example.data.model.HouseFloor
import com.example.data.model.HouseholdTaskEntity
import com.example.data.model.TaskCategory
import com.example.util.DateUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

object HearthsteadWidgetUpdater {
    const val ACTION_COMPLETE_TASK = "com.example.widget.ACTION_COMPLETE_TASK"
    const val EXTRA_TASK_ID = "extra_task_id"

    private val widgetScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun refreshAllAsync(context: Context) {
        val appContext = context.applicationContext
        widgetScope.launch {
            refreshAllNow(appContext)
        }
    }

    suspend fun refreshAllNow(context: Context) {
        val appContext = context.applicationContext
        val manager = AppWidgetManager.getInstance(appContext)
        val component = ComponentName(appContext, HearthsteadWidgetProvider::class.java)
        val widgetIds = manager.getAppWidgetIds(component)
        if (widgetIds.isEmpty()) return

        val database = HearthsteadDatabase.getInstance(appContext)
        val prefs = HouseholdPreferencesStore(appContext).getPreferencesOnce()
        val today = DateUtils.todayEpochDay()
        val isQuietHours = DateUtils.isEveningQuietHours()

        val allTasks = database.householdTaskDao().getAllTasksOnce()
        val eligible = selectPriorityTasks(
            tasks = allTasks,
            todayEpochDay = today,
            isQuietHours = isQuietHours
        )
        val dueTodayOrOverdueCount = eligible.count { it.nextDueEpochDay <= today }
        val overdueCount = eligible.count { it.nextDueEpochDay < today }
        val topThree = eligible.take(3)

        val statusText = when {
            overdueCount > 0 -> "$overdueCount overdue"
            dueTodayOrOverdueCount > 0 -> "$dueTodayOrOverdueCount due today"
            else -> appContext.getString(R.string.widget_all_clear_pill)
        }
        val subtitleText = if (isQuietHours) {
            "Quiet Mode (After 7 PM) · ${prefs.displayNameFor(prefs.effectiveRole)}"
        } else {
            "Today's Focus · ${prefs.displayNameFor(prefs.effectiveRole)}"
        }

        val launchIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val launchPendingIntent = PendingIntent.getActivity(
            appContext,
            1000,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val rowIds = listOf(R.id.widget_row_1, R.id.widget_row_2, R.id.widget_row_3)
        val titleIds = listOf(R.id.widget_task_1_title, R.id.widget_task_2_title, R.id.widget_task_3_title)
        val metaIds = listOf(R.id.widget_task_1_meta, R.id.widget_task_2_meta, R.id.widget_task_3_meta)
        val doneIds = listOf(R.id.widget_task_1_done, R.id.widget_task_2_done, R.id.widget_task_3_done)

        for (appWidgetId in widgetIds) {
            val views = RemoteViews(appContext.packageName, R.layout.widget_hearthstead_today)
            views.setTextViewText(R.id.widget_subtitle, subtitleText)
            views.setTextViewText(R.id.widget_status_pill, statusText)
            views.setOnClickPendingIntent(R.id.widget_header, launchPendingIntent)

            if (topThree.isEmpty()) {
                rowIds.forEach { views.setViewVisibility(it, View.GONE) }
                views.setViewVisibility(R.id.widget_empty_text, View.VISIBLE)
                views.setOnClickPendingIntent(R.id.widget_empty_text, launchPendingIntent)
            } else {
                views.setViewVisibility(R.id.widget_empty_text, View.GONE)
                for (i in 0 until 3) {
                    val task = topThree.getOrNull(i)
                    if (task == null) {
                        views.setViewVisibility(rowIds[i], View.GONE)
                    } else {
                        views.setViewVisibility(rowIds[i], View.VISIBLE)
                        views.setTextViewText(titleIds[i], task.title)
                        val floorPart = if (task.houseFloor != HouseFloor.WHOLE_HOME) {
                            "${task.houseFloor.shortLabel} · "
                        } else ""
                        val meta = "$floorPart${DateUtils.formatDueLabel(task.nextDueEpochDay, today)}"
                        views.setTextViewText(metaIds[i], meta)
                        views.setOnClickPendingIntent(rowIds[i], launchPendingIntent)

                        val completeIntent = Intent(appContext, HearthsteadWidgetProvider::class.java).apply {
                            action = ACTION_COMPLETE_TASK
                            putExtra(EXTRA_TASK_ID, task.id)
                        }
                        val completePendingIntent = PendingIntent.getBroadcast(
                            appContext,
                            2000 + (task.id.toInt() and 0xFFFF),
                            completeIntent,
                            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                        )
                        views.setOnClickPendingIntent(doneIds[i], completePendingIntent)
                    }
                }
            }

            manager.updateAppWidget(appWidgetId, views)
        }
    }

    internal fun selectPriorityTasks(
        tasks: List<HouseholdTaskEntity>,
        todayEpochDay: Long,
        isQuietHours: Boolean
    ): List<HouseholdTaskEntity> {
        return tasks
            .filter { it.category != TaskCategory.SEASONAL_AURORA }
            .filter { task ->
                if (!isQuietHours) true
                else task.isQuietAfterBedtime && task.houseFloor != HouseFloor.TOP_FLOOR
            }
            .sortedWith(
                compareBy<HouseholdTaskEntity> { it.nextDueEpochDay }
                    .thenByDescending { it.hasActiveHandoff }
                    .thenByDescending { it.isSurvivalEssential }
                    .thenBy { it.effortPoints }
            )
    }
}
