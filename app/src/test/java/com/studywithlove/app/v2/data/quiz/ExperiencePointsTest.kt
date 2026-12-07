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
}
