package com.majid.appblocker.domain.policy

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppInputValidatorTest {

    private val selfPackage = "com.majid.appblocker"

    @Test
    fun `rejects empty name and package`() {
        val result = AppInputValidator.validateCustomApp("  ", " ", selfPackage, 1000L)
        assertTrue(result is AppInputValidator.ValidationResult.Invalid)
    }

    @Test
    fun `rejects malformed package name`() {
        val result = AppInputValidator.validateCustomApp("My App", "not_a_package", selfPackage, 1000L)
        assertTrue(result is AppInputValidator.ValidationResult.Invalid)
    }

    @Test
    fun `rejects blocking self package`() {
        val result = AppInputValidator.validateCustomApp("App Blocker", selfPackage, selfPackage, 1000L)
        assertTrue(result is AppInputValidator.ValidationResult.Invalid)
    }

    @Test
    fun `accepts valid display name and package name`() {
        val result = AppInputValidator.validateCustomApp(
            rawDisplayName = "Snapchat",
            rawPackageName = "com.snapchat.android",
            selfPackageName = selfPackage,
            nowEpochMs = 12345L,
        )
        assertTrue(result is AppInputValidator.ValidationResult.Valid)
        val app = (result as AppInputValidator.ValidationResult.Valid).blockedApp
        assertEquals("Snapchat", app.displayName)
        assertEquals(setOf("com.snapchat.android"), app.packageNames)
        assertEquals(12345L, app.addedAtEpochMs)
    }

    @Test
    fun `accepts display name only for pre-install blocking`() {
        val result = AppInputValidator.validateCustomApp(
            rawDisplayName = "Telegram",
            rawPackageName = "",
            selfPackageName = selfPackage,
            nowEpochMs = 5000L,
        )
        assertTrue(result is AppInputValidator.ValidationResult.Valid)
        val app = (result as AppInputValidator.ValidationResult.Valid).blockedApp
        assertEquals("Telegram", app.displayName)
        assertTrue(app.packageNames.isEmpty())
        assertTrue("telegram" in app.searchableTerms())
    }
}
