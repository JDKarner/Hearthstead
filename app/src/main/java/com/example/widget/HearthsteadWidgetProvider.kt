package com.example.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import com.example.data.local.HearthsteadDatabase
import com.example.data.local.HouseholdPreferencesStore
import com.example.data.repository.HomeLedgerRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class HearthsteadWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                HearthsteadWidgetUpdater.refreshAllNow(appContext)
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == HearthsteadWidgetUpdater.ACTION_COMPLETE_TASK) {
            val taskId = intent.getLongExtra(HearthsteadWidgetUpdater.EXTRA_TASK_ID, -1L)
            if (taskId <= 0L) return
            val pendingResult = goAsync()
            val appContext = context.applicationContext
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                try {
                    val db = HearthsteadDatabase.getInstance(appContext)
                    val prefsStore = HouseholdPreferencesStore(appContext)
                    val repo = HomeLedgerRepository(db, prefsStore)
                    val prefs = prefsStore.getPreferencesOnce()
                    repo.completeTask(
                        taskId = taskId,
                        completedBy = prefs.effectiveRole
                    )
                    HearthsteadWidgetUpdater.refreshAllNow(appContext)
                    runCatching { repo.syncNow() }
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}
