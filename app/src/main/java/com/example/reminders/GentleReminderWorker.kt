package com.example.reminders

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import com.example.data.local.HearthsteadDatabase
import com.example.data.local.HouseholdPreferencesStore
import com.example.util.DateUtils
import java.util.Calendar
import java.util.concurrent.TimeUnit

class GentleReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val prefsStore = HouseholdPreferencesStore(applicationContext)
        val prefs = prefsStore.getPreferencesOnce()
        if (!prefs.remindersEnabled) return Result.success()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return Result.success()
        }

        val today = DateUtils.todayEpochDay()
        val hourOfDay = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val tasks = HearthsteadDatabase.getInstance(applicationContext).householdTaskDao().getAllTasksOnce()
        val lastNotified = mapOf(
            GentleReminderEvaluator.SLOT_MORNING to prefsStore.getLastNotifiedEpochDay(GentleReminderEvaluator.SLOT_MORNING),
            GentleReminderEvaluator.SLOT_EVENING to prefsStore.getLastNotifiedEpochDay(GentleReminderEvaluator.SLOT_EVENING),
            GentleReminderEvaluator.SLOT_SAFETY to prefsStore.getLastNotifiedEpochDay(GentleReminderEvaluator.SLOT_SAFETY)
        )

        val payload = GentleReminderEvaluator.evaluateReminder(
            hourOfDay = hourOfDay,
            todayEpochDay = today,
            preferences = prefs,
            tasks = tasks,
            lastNotifiedDayBySlot = lastNotified
        ) ?: return Result.success()

        ReminderScheduler.ensureChannel(applicationContext)
        postNotification(payload)
        prefsStore.markNotifiedEpochDay(payload.slotKey, today)
        return Result.success()
    }

    private fun postNotification(payload: ReminderNotificationPayload) {
        val launchIntent = Intent(applicationContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            applicationContext,
            payload.notificationId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(applicationContext, ReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notif_hearthstead)
            .setContentTitle(payload.title)
            .setContentText(payload.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(payload.body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        runCatching {
            NotificationManagerCompat.from(applicationContext).notify(payload.notificationId, notification)
        }
    }
}

object ReminderScheduler {
    const val CHANNEL_ID = "hearthstead_gentle_nudges"
    private const val UNIQUE_WORK_NAME = "hearthstead_gentle_reminders"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notif_channel_gentle_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notif_channel_gentle_desc)
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun syncSchedule(context: Context, enabled: Boolean) {
        val appContext = context.applicationContext
        val workManager = WorkManager.getInstance(appContext)
        if (enabled) {
            ensureChannel(appContext)
            val request = PeriodicWorkRequestBuilder<GentleReminderWorker>(1, TimeUnit.HOURS).build()
            workManager.enqueueUniquePeriodicWork(
                UNIQUE_WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        } else {
            workManager.cancelUniqueWork(UNIQUE_WORK_NAME)
        }
    }
}
