package com.studywithlove.app.v2.data.study

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class StudyStreakTest {
    private val today = LocalDate.of(2026, 12, 7)

    @Test
    fun currentStreakIncludesTodayAndConsecutivePreviousDays() {
        val dates = listOf(today.minusDays(2), today, today.minusDays(1), today.minusDays(1))
        assertEquals(3, calculateCurrentStreak(dates, today))
    }

    @Test
    fun currentStreakAllowsYesterdayButNotAnOlderLastActivity() {
        assertEquals(2, calculateCurrentStreak(listOf(today.minusDays(2), today.minusDays(1)), today))
        assertEquals(0, calculateCurrentStreak(listOf(today.minusDays(3)), today))
        assertEquals(0, calculateCurrentStreak(emptyList(), today))
    }

    @Test
    fun longestStreakFindsLongestConsecutiveRunAndIgnoresDuplicates() {
        val dates = listOf(
            today.minusDays(6), today.minusDays(5), today.minusDays(5),
            today.minusDays(3), today.minusDays(2), today.minusDays(1)
        )
        assertEquals(3, calculateLongestStreak(dates))
    }
}
