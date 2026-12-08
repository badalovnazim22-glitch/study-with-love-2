package com.studywithlove.app.v2.data.settings

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.pm.PackageManager
import com.studywithlove.app.v2.MainActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import androidx.core.content.ContextCompat
import java.util.Calendar

object StudyReminderScheduler {
    private const val REQUEST_CODE = 461
    private const val CHANNEL_ID = "study_reminders"

    fun schedule(context: Context, hour: Int, minute: Int, selectedDays: Set<Int>) {
        val validDays = selectedDays.filter { it in Calendar.SUNDAY..Calendar.SATURDAY }.toSet()
        if (validDays.isEmpty()) {
            cancel(context)
            return
        }
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, StudyReminderReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            context, REQUEST_CODE, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val next = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) add(Calendar.DAY_OF_YEAR, 1)
            var checkedDays = 0
            while (get(Calendar.DAY_OF_WEEK) !in validDays && checkedDays < 7) {
                add(Calendar.DAY_OF_YEAR, 1)
                checkedDays += 1
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && alarmManager.canScheduleExactAlarms()) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.timeInMillis, pending)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.timeInMillis, pending)
        }
    }

    fun cancel(context: Context) {
        val intent = Intent(context, StudyReminderReceiver::class.java)
        val pending = PendingIntent.getBroadcast(
            context, REQUEST_CODE, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        (context.getSystemService(Context.ALARM_SERVICE) as AlarmManager).cancel(pending)
    }

    internal fun showNotification(context: Context) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Напоминания об учёбе", NotificationManager.IMPORTANCE_DEFAULT).apply {
                    enableLights(true)
                    lightColor = android.graphics.Color.rgb(155, 140, 255)
                    enableVibration(true)
                    vibrationPattern = longArrayOf(0, 120, 70, 120)
                }
            )
        }
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(com.studywithlove.app.v2.R.drawable.ic_notification_study)
            .setContentIntent(
                PendingIntent.getActivity(
                    context,
                    REQUEST_CODE,
                    Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
            .setContentTitle("Время для небольшого занятия")
            .setContentText("Открой Study with Love и продолжи свой прогресс.")
            .setColor(android.graphics.Color.rgb(155, 140, 255))
            .setStyle(NotificationCompat.BigTextStyle().bigText("Открой Study with Love и продолжи свой прогресс."))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(REQUEST_CODE, notification)
    }
}

class StudyReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val reminder = SettingsStore(context.applicationContext).readReminderSettings()
                if (!reminder.enabled) {
                    StudyReminderScheduler.cancel(context)
                    return@launch
                }
                when (intent?.action) {
                    Intent.ACTION_BOOT_COMPLETED,
                    Intent.ACTION_MY_PACKAGE_REPLACED,
                    Intent.ACTION_TIMEZONE_CHANGED -> {
                        StudyReminderScheduler.schedule(context, reminder.hour, reminder.minute, reminder.days)
                    }
                    else -> {
                        StudyReminderScheduler.showNotification(context)
                        StudyReminderScheduler.schedule(context, reminder.hour, reminder.minute, reminder.days)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
