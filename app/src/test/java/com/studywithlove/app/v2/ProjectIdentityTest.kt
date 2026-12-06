package com.studywithlove.app.v2

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class ProjectIdentityTest {
    @Test
    fun appUsesConfiguredPackageAndVersion() {
        assertEquals("com.studywithlove.app.v2", BuildConfig.APPLICATION_ID)
        assertFalse("Version name must be configured", BuildConfig.VERSION_NAME.isBlank())
    }

    @Test
    fun appRequiresAndroidTwelveOrNewer() {
        assertEquals(31, BuildConfig.MIN_SUPPORTED_SDK)
    }
}
