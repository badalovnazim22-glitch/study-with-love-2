package com.studywithlove.app.v2

import com.studywithlove.app.v2.presentation.study.remainingStudySeconds
import com.studywithlove.app.v2.data.study.focusBreakMinutes
import org.junit.Assert.assertEquals
import org.junit.Test

class StudyTimerTest {
    @Test
    fun roundsUpPartialSecondForStableCountdownDisplay() {
        assertEquals(2, remainingStudySeconds(deadlineMillis = 2_001L, nowMillis = 1_000L))
        assertEquals(1, remainingStudySeconds(deadlineMillis = 2_000L, nowMillis = 1_001L))
    }

    @Test
    fun returnsZeroAtOrAfterDeadline() {
        assertEquals(0, remainingStudySeconds(deadlineMillis = 10_000L, nowMillis = 10_000L))
        assertEquals(0, remainingStudySeconds(deadlineMillis = 10_000L, nowMillis = 12_500L))
    }

    @Test
    fun givesLongBreakAfterEveryFourthFocusCycle() {
        assertEquals(5, focusBreakMinutes(1))
        assertEquals(5, focusBreakMinutes(3))
        assertEquals(15, focusBreakMinutes(4))
        assertEquals(5, focusBreakMinutes(5))
        assertEquals(15, focusBreakMinutes(8))
    }

    @Test
    fun returnsExpectedRemainingMinutesAndSeconds() {
        assertEquals(1_500, remainingStudySeconds(deadlineMillis = 1_500_000L, nowMillis = 0L))
        assertEquals(59, remainingStudySeconds(deadlineMillis = 60_000L, nowMillis = 1_001L))
    }
}
