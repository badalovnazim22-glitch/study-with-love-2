package com.studywithlove.app.v2

import org.junit.Assert.assertEquals
import org.junit.Test

class ProjectIdentityTest {
    @Test
    fun appUsesConfiguredPackageAndVersion() {
        assertEquals("com.studywithlove.app.v2", BuildConfig.APPLICATION_ID)
        assertEquals("6.0.1", BuildConfig.VERSION_NAME)
    }

    @Test
    fun appRequiresAndroidTwelveOrNewer() {
        assertEquals(31, BuildConfig.MIN_SUPPORTED_SDK)
    }
}
