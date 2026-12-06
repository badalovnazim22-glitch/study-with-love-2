package com.studywithlove.app.v2

import org.junit.Assert.assertEquals
import org.junit.Test

class ProjectIdentityTest {
    @Test
    fun applicationIdIsIndependentFromLegacyApp() {
        assertEquals("com.studywithlove.app.v2", BuildConfig.APPLICATION_ID)
    }
}
