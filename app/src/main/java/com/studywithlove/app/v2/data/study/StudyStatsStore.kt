package com.studywithlove.app.v2.data.study

import android.content.Context
import androidx.room.withTransaction
import com.studywithlove.app.v2.data.database.LegacyDataStoreMigrator
import com.studywithlove.app.v2.data.database.StudyDatabase
import com.studywithlove.app.v2.data.database.StudyStatsEntity
import com.studywithlove.app.v2.data.database.StudySessionEntity
import com.studywithlove.app.v2.data.database.StudyActivityDayEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle
import java.time.Instant
import java.util.Locale

internal fun calculateCurrentStreak(activityDates: List<LocalDate>, today: LocalDate): Int {
    val dates = activityDates.distinct().sorted()
    val last = dates.lastOrNull() ?: return 0
    if (last != today && last != today.minusDays(1)) return 0
    var streak = 0
    var expected = last
    for (date in dates.asReversed()) {
        if (date == expected) {
            streak++
            expected = expected.minusDays(1)
        } else if (date.isBefore(expected)) break
    }
    return streak
}

internal fun calculateLongestStreak(activityDates: List<LocalDate>): Int {
    var best = 0
    var run = 0
    var previous: LocalDate? = null
    activityDates.distinct().sorted().forEach { date ->
        run = if (previous?.plusDays(1) == date) run + 1 else 1
        best = maxOf(best, run)
        previous = date
    }
    return best
}

data class WeeklyStudyDay(val label: String, val sessions: Int)
data class DailyStudyActivity(val label: String, val sessions: Int)

data class StudyActivitySummary(
    val studyDays: Int,
    val currentStreak: Int,
    val longestStreak: Int,
    val weeklyActivity: List<WeeklyStudyDay>,
    val heatmapActivity: List<DailyStudyActivity>
)

class StudyStatsStore(context: Context) {
    private val database = StudyDatabase.get(context)
    private val migrator = LegacyDataStoreMigrator(context.applicationContext, database)

    val completedSessions: Flow<Int> = flow {
        migrator.migrateIfNeeded()
        emitAll(database.studyStatsDao().observeStats().map { it?.completedSessions ?: 0 })
    }

    // A study day is any calendar day with a completed focus session OR a finished quiz.
    // Derive streaks from the activity history, so quiz practice is counted too.
    private val activityDates: Flow<List<LocalDate>> = flow {
        migrator.migrateIfNeeded()
        emitAll(database.studySessionDao().observeAllStudyActivity().map { dates ->
            dates.mapNotNull { value -> runCatching { LocalDate.parse(value) }.getOrNull() }.distinct().sorted()
        })
    }

    val studyDays: Flow<Int> = activityDates.map { it.size }

    val currentStreak: Flow<Int> = activityDates.map { dates ->
        calculateCurrentStreak(dates, LocalDate.now())
    }

    val weeklyActivity: Flow<List<WeeklyStudyDay>> = activityDates.map { dates ->
        val today = LocalDate.now()
        val firstDay = today.minusDays(6)
        val active = dates.toSet()
        (0L..6L).map { offset ->
            val date = firstDay.plusDays(offset)
            WeeklyStudyDay(
                date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale("ru"))
                    .replaceFirstChar { it.uppercase(Locale("ru")) },
                if (date in active) 1 else 0
            )
        }
    }

    val heatmapActivity: Flow<List<DailyStudyActivity>> = activityDates.map { dates ->
        val today = LocalDate.now()
        val firstDay = today.minusDays(27)
        val active = dates.toSet()
        (0L..27L).map { offset ->
            val date = firstDay.plusDays(offset)
            DailyStudyActivity(date.dayOfMonth.toString(), if (date in active) 1 else 0)
        }
    }


    // One Room observation feeds the dashboard's streak, weekly and heatmap metrics.
    // This avoids opening several identical database observers for the same activity dates.
    val activitySummary: Flow<StudyActivitySummary> = activityDates.map { dates ->
        val today = LocalDate.now()
        val firstWeekDay = today.minusDays(6)
        val firstHeatmapDay = today.minusDays(27)
        val active = dates.toSet()
        StudyActivitySummary(
            studyDays = dates.size,
            currentStreak = calculateCurrentStreak(dates, today),
            longestStreak = calculateLongestStreak(dates),
            weeklyActivity = (0L..6L).map { offset ->
                val date = firstWeekDay.plusDays(offset)
                WeeklyStudyDay(
                    date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale("ru"))
                        .replaceFirstChar { it.uppercase(Locale("ru")) },
                    if (date in active) 1 else 0
                )
            },
            heatmapActivity = (0L..27L).map { offset ->
                val date = firstHeatmapDay.plusDays(offset)
                DailyStudyActivity(date.dayOfMonth.toString(), if (date in active) 1 else 0)
            }
        )
    }

    val longestStreak: Flow<Int> = activityDates.map(::calculateLongestStreak)

    val minutesBySubject: Flow<List<com.studywithlove.app.v2.data.database.SubjectStudyMinutes>> = flow {
        migrator.migrateIfNeeded()
        emitAll(database.studySessionDao().observeMinutesBySubject())
    }

    suspend fun recordCompletedSession(durationMinutes: Int = 25, subject: String = "Без предмета", taskId: Long? = null, lessonId: Long? = null) {
        migrator.migrateIfNeeded()
        database.withTransaction {
            val completedAt = System.currentTimeMillis()
            database.studySessionDao().insert(StudySessionEntity(completedAtEpochMillis = completedAt, durationMinutes = durationMinutes.coerceIn(1, 240), subject = subject.trim().ifBlank { "Без предмета" }, taskId = taskId, lessonId = lessonId))
            val activityDate = Instant.ofEpochMilli(completedAt).atZone(ZoneId.systemDefault()).toLocalDate()
            database.studySessionDao().recordActivityDay(StudyActivityDayEntity(activityDate.toString()))
            val previous = database.studyStatsDao().getStats() ?: StudyStatsEntity()
            val today = LocalDate.now()
            database.studyStatsDao().saveStats(
                previous.copy(
                    completedSessions = previous.completedSessions + 1,
                    lastStudyDate = today.toString()
                )
            )
        }
    }
}
