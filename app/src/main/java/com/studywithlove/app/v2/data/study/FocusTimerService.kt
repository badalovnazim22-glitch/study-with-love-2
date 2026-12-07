package com.studywithlove.app.v2.data.study

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.studywithlove.app.v2.MainActivity
import com.studywithlove.app.v2.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

internal data class FocusTimerSnapshot(
    val remainingSeconds: Int,
    val isRunning: Boolean,
    val isBreak: Boolean,
    val completedCycles: Int,
    val defaultMinutes: Int,
    val deadlineMillis: Long
)

class FocusTimerService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private val prefs by lazy { getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE) }
    private var deadlineMillis = 0L

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> startTimer(intent)
            ACTION_PAUSE -> pauseTimer()
            ACTION_RESET -> resetTimer(intent.getIntExtra(EXTRA_MINUTES, 25))
            else -> restoreTimer()
        }
        return START_STICKY
    }

    private fun startTimer(intent: Intent) {
        val seconds = intent.getIntExtra(EXTRA_SECONDS, 25 * 60).coerceAtLeast(1)
        deadlineMillis = System.currentTimeMillis() + seconds * 1_000L
        prefs.edit()
            .putBoolean(KEY_RUNNING, true)
            .putBoolean(KEY_BREAK, intent.getBooleanExtra(EXTRA_IS_BREAK, false))
            .putInt(KEY_CYCLES, intent.getIntExtra(EXTRA_CYCLES, readSnapshot(this).completedCycles))
            .putInt(KEY_DEFAULT_MINUTES, intent.getIntExtra(EXTRA_MINUTES, 25).coerceIn(15, 45))
            .putLong(KEY_DEADLINE, deadlineMillis)
            .putString(KEY_SUBJECT, intent.getStringExtra(EXTRA_SUBJECT) ?: "Без предмета")
            .putLong(KEY_TASK_ID, intent.getLongExtra(EXTRA_TASK_ID, NO_ID))
            .putLong(KEY_LESSON_ID, intent.getLongExtra(EXTRA_LESSON_ID, NO_ID))
            .apply()
        startForeground(ONGOING_NOTIFICATION_ID, buildOngoingNotification(seconds, intent.getBooleanExtra(EXTRA_IS_BREAK, false)))
        handler.removeCallbacks(tickRunnable)
        handler.post(tickRunnable)
    }

    private fun restoreTimer() {
        if (!prefs.getBoolean(KEY_RUNNING, false)) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return
        }
        deadlineMillis = prefs.getLong(KEY_DEADLINE, 0L)
        if (deadlineMillis <= 0L) {
            pauseTimer()
            return
        }
        val remaining = remainingSeconds()
        startForeground(ONGOING_NOTIFICATION_ID, buildOngoingNotification(remaining, prefs.getBoolean(KEY_BREAK, false)))
        handler.removeCallbacks(tickRunnable)
        handler.post(tickRunnable)
    }

    private fun pauseTimer() {
        val remaining = remainingSeconds()
        handler.removeCallbacks(tickRunnable)
        prefs.edit().putBoolean(KEY_RUNNING, false).putInt(KEY_REMAINING, remaining).putLong(KEY_DEADLINE, 0L).apply()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun resetTimer(minutes: Int) {
        handler.removeCallbacks(tickRunnable)
        val safeMinutes = minutes.coerceIn(15, 45)
        prefs.edit()
            .putBoolean(KEY_RUNNING, false)
            .putBoolean(KEY_BREAK, false)
            .putInt(KEY_DEFAULT_MINUTES, safeMinutes)
            .putInt(KEY_REMAINING, safeMinutes * 60)
            .putLong(KEY_DEADLINE, 0L)
            .apply()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun remainingSeconds(): Int {
        val millis = (deadlineMillis - System.currentTimeMillis()).coerceAtLeast(0L)
        return ((millis + 999L) / 1_000L).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    }

    private val tickRunnable = object : Runnable {
        override fun run() {
            if (!prefs.getBoolean(KEY_RUNNING, false)) return
            val remaining = remainingSeconds()
            prefs.edit().putInt(KEY_REMAINING, remaining).apply()
            if (remaining <= 0) {
                completeCurrentPhase()
            } else {
                val isBreak = prefs.getBoolean(KEY_BREAK, false)
                val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
                manager.notify(ONGOING_NOTIFICATION_ID, buildOngoingNotification(remaining, isBreak))
                handler.postDelayed(this, 1_000L)
            }
        }
    }

    private fun completeCurrentPhase() {
        handler.removeCallbacks(tickRunnable)
        val wasBreak = prefs.getBoolean(KEY_BREAK, false)
        val cycles = prefs.getInt(KEY_CYCLES, 0)
        val defaultMinutes = prefs.getInt(KEY_DEFAULT_MINUTES, 25).coerceIn(15, 45)
        prefs.edit().putBoolean(KEY_RUNNING, false).putLong(KEY_DEADLINE, 0L).apply()

        if (!wasBreak) {
            val completedCycles = cycles + 1
            val breakMinutes = if (completedCycles % 4 == 0) LONG_BREAK_MINUTES else SHORT_BREAK_MINUTES
            prefs.edit()
                .putInt(KEY_CYCLES, completedCycles)
                .putBoolean(KEY_BREAK, true)
                .putInt(KEY_REMAINING, breakMinutes * 60)
                .apply()

            val subject = prefs.getString(KEY_SUBJECT, "Без предмета") ?: "Без предмета"
            val taskId = prefs.getLong(KEY_TASK_ID, NO_ID).takeIf { it != NO_ID }
            val lessonId = prefs.getLong(KEY_LESSON_ID, NO_ID).takeIf { it != NO_ID }
            CoroutineScope(Dispatchers.IO).launch {
                runCatching {
                    com.studywithlove.app.v2.data.study.StudyStatsStore(applicationContext)
                        .recordCompletedSession(defaultMinutes, subject, taskId, lessonId)
                }
            }
            showCompletionNotification(
                "Фокус завершён",
                if (breakMinutes == LONG_BREAK_MINUTES) "Четыре цикла готовы — время для длинного перерыва на 15 минут." else "Отдохни 5 минут перед следующим циклом."
            )
        } else {
            prefs.edit()
                .putBoolean(KEY_BREAK, false)
                .putInt(KEY_REMAINING, defaultMinutes * 60)
                .apply()
            showCompletionNotification("Перерыв завершён", "Можно возвращаться к занятиям.")
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun buildOngoingNotification(seconds: Int, isBreak: Boolean) =
        NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_study)
            .setContentTitle(if (isBreak) "Перерыв идёт" else "Режим фокуса")
            .setContentText("Осталось %02d:%02d".format(seconds / 60, seconds % 60))
            .setContentIntent(openAppPendingIntent())
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

    private fun showCompletionNotification(title: String, message: String) {
        val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(
            COMPLETION_NOTIFICATION_ID,
            NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification_study)
                .setContentTitle(title)
                .setContentText(message)
                .setContentIntent(openAppPendingIntent())
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .build()
        )
    }

    private fun openAppPendingIntent(): PendingIntent =
        PendingIntent.getActivity(
            this,
            780,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Таймер занятий", NotificationManager.IMPORTANCE_LOW).apply {
                    description = "Статус активного таймера и завершение учебных циклов"
                }
            )
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        handler.removeCallbacks(tickRunnable)
        super.onDestroy()
    }

    companion object {
        private const val PREFS_NAME = "focus_timer_service"
        private const val CHANNEL_ID = "focus_timer"
        private const val ONGOING_NOTIFICATION_ID = 7801
        private const val COMPLETION_NOTIFICATION_ID = 7802
        private const val SHORT_BREAK_MINUTES = 5
        private const val LONG_BREAK_MINUTES = 15
        private const val NO_ID = Long.MIN_VALUE

        const val ACTION_START = "com.studywithlove.app.v2.focus.START"
        const val ACTION_PAUSE = "com.studywithlove.app.v2.focus.PAUSE"
        const val ACTION_RESET = "com.studywithlove.app.v2.focus.RESET"
        const val EXTRA_SECONDS = "seconds"
        const val EXTRA_IS_BREAK = "is_break"
        const val EXTRA_CYCLES = "cycles"
        const val EXTRA_MINUTES = "minutes"
        const val EXTRA_SUBJECT = "subject"
        const val EXTRA_TASK_ID = "task_id"
        const val EXTRA_LESSON_ID = "lesson_id"

        private const val KEY_RUNNING = "running"
        private const val KEY_BREAK = "break"
        private const val KEY_CYCLES = "cycles"
        private const val KEY_DEFAULT_MINUTES = "default_minutes"
        private const val KEY_DEADLINE = "deadline"
        private const val KEY_REMAINING = "remaining"
        private const val KEY_SUBJECT = "subject"
        private const val KEY_TASK_ID = "task_id"
        private const val KEY_LESSON_ID = "lesson_id"

        fun start(
            context: Context,
            seconds: Int,
            isBreak: Boolean,
            cycles: Int,
            defaultMinutes: Int,
            subject: String,
            taskId: Long?,
            lessonId: Long?
        ) {
            val intent = Intent(context, FocusTimerService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_SECONDS, seconds)
                putExtra(EXTRA_IS_BREAK, isBreak)
                putExtra(EXTRA_CYCLES, cycles)
                putExtra(EXTRA_MINUTES, defaultMinutes)
                putExtra(EXTRA_SUBJECT, subject)
                putExtra(EXTRA_TASK_ID, taskId ?: NO_ID)
                putExtra(EXTRA_LESSON_ID, lessonId ?: NO_ID)
            }
            ContextCompat.startForegroundService(context, intent)
        }

        fun pause(context: Context) {
            context.startService(Intent(context, FocusTimerService::class.java).setAction(ACTION_PAUSE))
        }

        fun reset(context: Context, minutes: Int) {
            context.startService(
                Intent(context, FocusTimerService::class.java)
                    .setAction(ACTION_RESET)
                    .putExtra(EXTRA_MINUTES, minutes)
            )
        }

        fun readSnapshot(context: Context): FocusTimerSnapshot {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val running = prefs.getBoolean(KEY_RUNNING, false)
            val deadline = prefs.getLong(KEY_DEADLINE, 0L)
            val storedRemaining = prefs.getInt(KEY_REMAINING, prefs.getInt(KEY_DEFAULT_MINUTES, 25) * 60)
            val remaining = if (running && deadline > 0L) {
                (((deadline - System.currentTimeMillis()).coerceAtLeast(0L) + 999L) / 1_000L).toInt()
            } else storedRemaining
            return FocusTimerSnapshot(
                remainingSeconds = remaining,
                isRunning = running && remaining > 0,
                isBreak = prefs.getBoolean(KEY_BREAK, false),
                completedCycles = prefs.getInt(KEY_CYCLES, 0),
                defaultMinutes = prefs.getInt(KEY_DEFAULT_MINUTES, 25).coerceIn(15, 45),
                deadlineMillis = if (running && remaining > 0) deadline else 0L
            )
        }
    }
}
