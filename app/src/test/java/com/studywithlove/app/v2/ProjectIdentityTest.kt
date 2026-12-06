package com.studywithlove.app.v2

import org.junit.Assert.assertEquals
import org.junit.Test

class ProjectIdentityTest {
    @Test
    fun appUsesIndependentPackageAndVersion() {
        assertEquals("com.studywithlove.app.v2", BuildConfig.APPLICATION_ID)
        assertEquals("2.0.0", BuildConfig.VERSION_NAME)
    }

    @Test
    fun appRequiresAndroidTwelveOrNewer() {
        assertEquals(31, BuildConfig.MIN_SUPPORTED_SDK)
    }
}
