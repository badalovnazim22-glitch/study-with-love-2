package com.studywithlove.app.v2.data.quiz

import org.junit.Assert.assertEquals
import org.junit.Test

class ExperiencePointsTest {
    @Test
    fun accumulatesEarnedPointsWithoutChangingTotalForNegativeRewards() {
        assertEquals(125, updatedExperiencePoints(100, 25))
        assertEquals(100, updatedExperiencePoints(100, -5))
        assertEquals(0, updatedExperiencePoints(-10, -1))
    }

    @Test
    fun preventsIntegerOverflowWhenAddingExperience() {
        assertEquals(Int.MAX_VALUE, updatedExperiencePoints(Int.MAX_VALUE - 2, 10))
    }
    @Test
    fun schedulesMistakeReviewsWithIncreasingIntervals() {
        val now = 1_000_000L
        assertEquals(now + 86_400_000L, nextMistakeReviewAt(now, 0))
        assertEquals(now + 3 * 86_400_000L, nextMistakeReviewAt(now, 1))
        assertEquals(now + 7 * 86_400_000L, nextMistakeReviewAt(now, 2))
        assertEquals(now + 14 * 86_400_000L, nextMistakeReviewAt(now, 3))
        assertEquals(now + 30 * 86_400_000L, nextMistakeReviewAt(now, 4))
    }
}
