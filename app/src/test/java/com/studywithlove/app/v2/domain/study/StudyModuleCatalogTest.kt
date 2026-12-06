package com.studywithlove.app.v2.domain.study

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StudyModuleCatalogTest {
    @Test
    fun catalogContainsTheCoreLearningCapabilities() {
        assertEquals(3, StudyModuleCatalog.modules.size)
        assertTrue(StudyModuleCatalog.modules.contains(StudyModule.PROGRESS))
        assertTrue(StudyModuleCatalog.modules.contains(StudyModule.ACHIEVEMENTS))
        assertTrue(StudyModuleCatalog.modules.contains(StudyModule.ATMOSPHERE))
        assertTrue(!StudyModuleCatalog.modules.contains(StudyModule.STUDY))
        assertTrue(!StudyModuleCatalog.modules.contains(StudyModule.EXAM))
        assertTrue(!StudyModuleCatalog.modules.contains(StudyModule.QUIZ))
        assertTrue(!StudyModuleCatalog.modules.contains(StudyModule.PLANNER))
    }

    @Test
    fun quizDescriptionKeepsBothLearningSubjects() {
        assertTrue(StudyModule.QUIZ.shortDescription.contains("Математика"))
        assertTrue(StudyModule.QUIZ.shortDescription.contains("English"))
    }
}
