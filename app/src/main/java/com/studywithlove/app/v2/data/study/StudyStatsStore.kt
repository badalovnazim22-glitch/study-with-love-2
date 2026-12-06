package com.studywithlove.app.v2.data.study

import android.content.Context
import androidx.room.withTransaction
import com.studywithlove.app.v2.data.database.LegacyDataStoreMigrator
import com.studywithlove.app.v2.data.database.StudyDatabase
import com.studywithlove.app.v2.data.database.StudyStatsEntity
import com.studywithlove.app.v2.data.database.StudySessionEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle
import java.time.Instant
import java.util.Locale

data class WeeklyStudyDay(val label: String, val sessions: Int)
data class DailyStudyActivity(val label: String, val sessions: Int)

class StudyStatsStore(context: Context) {
    private val database = StudyDatabase.get(context)
    private val migrator = LegacyDataStoreMigrator(context.applicationContext, database)

    val completedSessions: Flow<Int> = flow {
        migrator.migrateIfNeeded()
        emitAll(database.studyStatsDao().observeStats().map { it?.completedSessions ?: 0 })
    }

    val currentStreak: Flow<Int> = flow {
        migrator.migrateIfNeeded()
        emitAll(database.studyStatsDao().observeStats().map { stats ->
            val lastDate = stats?.lastStudyDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            if (lastDate == LocalDate.now() || lastDate == LocalDate.now().minusDays(1)) {
                stats?.currentStreak ?: 0
            } else 0
        })
    }

    val weeklyActivity: Flow<List<WeeklyStudyDay>> = flow {
        migrator.migrateIfNeeded()
        val today = LocalDate.now()
        val firstDay = today.minusDays(6)
        val startMillis = firstDay.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        emitAll(database.studySessionDao().observeSince(startMillis).map { timestamps ->
            val counts = timestamps.mapNotNull { timestamp ->
                runCatching {
                    Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).toLocalDate()
                }.getOrNull()
            }.groupingBy { it }.eachCount()
            (0L..6L).map { offset ->
                val date = firstDay.plusDays(offset)
                WeeklyStudyDay(
                    date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale("ru"))
                        .replaceFirstChar { it.uppercase(Locale("ru")) },
                    counts[date] ?: 0
                )
            }
        })
    }

    val heatmapActivity: Flow<List<DailyStudyActivity>> = flow {
        migrator.migrateIfNeeded()
        val today = LocalDate.now()
        val firstDay = today.minusDays(27)
        val startMillis = firstDay.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
        emitAll(database.studySessionDao().observeSince(startMillis).map { timestamps ->
            val counts = timestamps.mapNotNull { timestamp ->
                runCatching { Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).toLocalDate() }.getOrNull()
            }.groupingBy { it }.eachCount()
            (0L..27L).map { offset ->
                val date = firstDay.plusDays(offset)
                DailyStudyActivity(date.dayOfMonth.toString(), counts[date] ?: 0)
            }
        })
    }

    val longestStreak: Flow<Int> = flow {
        migrator.migrateIfNeeded()
        emitAll(database.studyStatsDao().observeStats().map { it?.longestStreak ?: 0 })
    }

    suspend fun recordCompletedSession() {
        migrator.migrateIfNeeded()
        database.withTransaction {
            database.studySessionDao().insert(StudySessionEntity(completedAtEpochMillis = System.currentTimeMillis()))
            val previous = database.studyStatsDao().getStats() ?: StudyStatsEntity()
            val today = LocalDate.now()
            val lastDate = previous.lastStudyDate?.let {
                runCatching { LocalDate.parse(it) }.getOrNull()
            }
            val nextStreak = when {
                lastDate == today -> previous.currentStreak
                lastDate == today.minusDays(1) -> previous.currentStreak + 1
                else -> 1
            }
            database.studyStatsDao().saveStats(
                previous.copy(
                    completedSessions = previous.completedSessions + 1,
                    currentStreak = nextStreak,
                    longestStreak = maxOf(previous.longestStreak, nextStreak),
                    lastStudyDate = today.toString()
                )
            )
        }
    }
}
