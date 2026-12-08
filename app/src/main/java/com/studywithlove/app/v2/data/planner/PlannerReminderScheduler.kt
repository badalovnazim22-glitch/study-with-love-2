package com.studywithlove.app.v2.data.planner

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.studywithlove.app.v2.MainActivity
import com.studywithlove.app.v2.R
import com.studywithlove.app.v2.data.database.LegacyDataStoreMigrator
import com.studywithlove.app.v2.data.database.StudyDatabase
import com.studywithlove.app.v2.data.settings.SettingsStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId

private const val PLANNER_CHANNEL_ID = "planner_due_dates"

object PlannerReminderScheduler {

    suspend fun restoreAll(context: Context) {
        val appContext = context.applicationContext
        val database = StudyDatabase.get(appContext)
        LegacyDataStoreMigrator(appContext, database).migrateIfNeeded()
        val settings = SettingsStore(appContext)
        val enabled = settings.readDeadlineRemindersEnabled()
        val reminderTime = settings.readDeadlineReminderTime()
        database.plannerTaskDao().observeTasksSnapshot().forEach { task ->
            if (!task.isCompleted && enabled) schedule(appContext, task.id, task.title, task.dueAtEpochMillis, reminderTime.first, reminderTime.second)
            else cancel(appContext, task.id)
        }
    }

    fun schedule(context: Context, taskId: Long, title: String, dueAtEpochMillis: Long?, hour: Int, minute: Int) {
        cancel(context, taskId)
        if (dueAtEpochMillis == null) return
        val zone = ZoneId.systemDefault()
        val dueDate = Instant.ofEpochMilli(dueAtEpochMillis).atZone(zone).toLocalDate()
        val safeHour = hour.coerceIn(0, 23)
        val safeMinute = minute.coerceIn(0, 59)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val now = System.currentTimeMillis()

        fun addAlarm(date: java.time.LocalDate, reminderType: String, offset: Int) {
            val triggerAt = date.atTime(safeHour, safeMinute).atZone(zone).toInstant().toEpochMilli()
            if (triggerAt <= now) return
            val requestCode = taskId.hashCode() * 2 + offset
            val intent = Intent(context, PlannerReminderReceiver::class.java)
                .putExtra("task_id", taskId)
                .putExtra("task_title", title)
                .putExtra("reminder_type", reminderType)
            val pending = PendingIntent.getBroadcast(
                context, requestCode, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pending)
            }
        }

        addAlarm(dueDate.minusDays(1), "tomorrow", 1)
        addAlarm(dueDate, "today", 2)
    }

    fun cancel(context: Context, taskId: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        listOf(1, 2).forEach { offset ->
            val pending = PendingIntent.getBroadcast(
                context, taskId.hashCode() * 2 + offset,
                Intent(context, PlannerReminderReceiver::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager.cancel(pending)
        }
        val legacyPending = PendingIntent.getBroadcast(
            context, taskId.hashCode(), Intent(context, PlannerReminderReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(legacyPending)
    }
}

class PlannerReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(
                NotificationChannel(PLANNER_CHANNEL_ID, "Сроки уроков", NotificationManager.IMPORTANCE_DEFAULT)
            )
        }
        val taskId = intent?.getLongExtra("task_id", 0L) ?: 0L
        val openApp = PendingIntent.getActivity(
            context, taskId.hashCode(),
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, PLANNER_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_study)
            .setContentTitle(if (intent?.getStringExtra("reminder_type") == "tomorrow") "Завтра срок задачи" else "Сегодня срок задачи")
            .setContentText(intent?.getStringExtra("task_title") ?: "Проверь свой учебный план")
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        NotificationManagerCompat.from(context).notify(taskId.hashCode(), notification)
    }
}


/** Restores planner deadline alarms after reboot and after an APK replacement. */
class PlannerReminderRestoreReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED &&
            intent?.action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                PlannerReminderScheduler.restoreAll(context.applicationContext)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
