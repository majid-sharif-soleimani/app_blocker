package com.majid.appblocker.domain.policy

import com.majid.appblocker.domain.model.AppMode
import com.majid.appblocker.domain.model.EnforcementDecision
import com.majid.appblocker.domain.model.PresetApps
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BlockEvaluationEngineTest {

    private val selfPackage = "com.majid.appblocker"
    private val engine = BlockEvaluationEngine(selfPackageName = selfPackage)

    @Test
    fun `allows self package in both modes`() {
        val decision = engine.evaluate(
            mode = AppMode.ARMED,
            blockedApps = PresetApps.all,
            foregroundPackage = selfPackage,
            windowTexts = listOf("App Blocker", "Uninstall"),
        )
        assertEquals(EnforcementDecision.Allow, decision)
    }

    @Test
    fun `blocks direct launch of blocked preset app`() {
        val decision = engine.evaluate(
            mode = AppMode.PREPARATION,
            blockedApps = listOf(PresetApps.instagram, PresetApps.tikTok),
            foregroundPackage = "com.instagram.android",
            windowTexts = emptyList(),
        )
        assertTrue(decision is EnforcementDecision.BlockAppLaunch)
        assertEquals("Instagram", (decision as EnforcementDecision.BlockAppLaunch).appDisplayName)
    }

    @Test
    fun `blocks installation of blocked app in Google Play Store`() {
        val decision = engine.evaluate(
            mode = AppMode.ARMED,
            blockedApps = listOf(PresetApps.linkedIn),
            foregroundPackage = "com.android.vending",
            windowTexts = listOf("LinkedIn: Jobs & Business News", "Install", "Reviews"),
        )
        assertTrue(decision is EnforcementDecision.BlockAppInstallation)
        assertEquals("LinkedIn", (decision as EnforcementDecision.BlockAppInstallation).appDisplayName)
    }

    @Test
    fun `allows Play Store browsing for non-blocked app`() {
        val decision = engine.evaluate(
            mode = AppMode.ARMED,
            blockedApps = listOf(PresetApps.facebook),
            foregroundPackage = "com.android.vending",
            windowTexts = listOf("Calculator", "Install"),
        )
        assertEquals(EnforcementDecision.Allow, decision)
    }

    @Test
    fun `blocks installation via package installer`() {
        val decision = engine.evaluate(
            mode = AppMode.ARMED,
            blockedApps = listOf(PresetApps.tikTok),
            foregroundPackage = "com.google.android.packageinstaller",
            windowTexts = listOf("Do you want to install TikTok?"),
        )
        assertTrue(decision is EnforcementDecision.BlockAppInstallation)
        assertEquals("TikTok", (decision as EnforcementDecision.BlockAppInstallation).appDisplayName)
    }

    @Test
    fun `allows uninstalling App Blocker in PREPARATION mode`() {
        val decision = engine.evaluate(
            mode = AppMode.PREPARATION,
            blockedApps = PresetApps.all,
            foregroundPackage = "com.android.settings",
            windowTexts = listOf("App info", "App Blocker", "Uninstall", "Force stop"),
        )
        assertEquals(EnforcementDecision.Allow, decision)
    }

    @Test
    fun `blocks uninstalling or tampering with App Blocker in ARMED mode`() {
        val decision = engine.evaluate(
            mode = AppMode.ARMED,
            blockedApps = PresetApps.all,
            foregroundPackage = "com.android.settings",
            windowTexts = listOf("App info", "App Blocker", "Uninstall", "Force stop"),
        )
        assertTrue(decision is EnforcementDecision.BlockTampering)
    }

    @Test
    fun `blocks deactivating Device Admin for App Blocker in ARMED mode`() {
        val decision = engine.evaluate(
            mode = AppMode.ARMED,
            blockedApps = emptyList(),
            foregroundPackage = "com.android.settings",
            windowTexts = listOf("Device admin apps", "App Blocker Admin", "Deactivate this device admin app"),
        )
        assertTrue(decision is EnforcementDecision.BlockTampering)
    }

    @Test
    fun `supports custom injected EnforcementRule without modifying engine`() {
        val customRule = EnforcementRule { ctx ->
            if (ctx.foregroundPackage == "com.custom.blocked") {
                EnforcementDecision.BlockAppLaunch("Custom", ctx.foregroundPackage)
            } else {
                null
            }
        }
        val extensibleEngine = BlockEvaluationEngine(
            selfPackageName = selfPackage,
            rules = listOf(customRule),
        )

        val decision = extensibleEngine.evaluate(
            mode = AppMode.PREPARATION,
            blockedApps = emptyList(),
            foregroundPackage = "com.custom.blocked",
            windowTexts = emptyList(),
        )
        assertTrue(decision is EnforcementDecision.BlockAppLaunch)
    }

    @Test
    fun `blocks clearing cache or storage of App Blocker in ARMED mode`() {
        val decision = engine.evaluate(
            mode = AppMode.ARMED,
            blockedApps = emptyList(),
            foregroundPackage = "com.android.settings",
            windowTexts = listOf("Storage & cache", "App Blocker", "Clear cache", "Clear storage"),
        )
        assertTrue(decision is EnforcementDecision.BlockTampering)
    }

    @Test
    fun `blocks killing App Blocker from security manager in ARMED mode`() {
        val decision = engine.evaluate(
            mode = AppMode.ARMED,
            blockedApps = emptyList(),
            foregroundPackage = "com.miui.securitycenter",
            windowTexts = listOf("App Blocker", "End task", "Kill"),
        )
        assertTrue(decision is EnforcementDecision.BlockTampering)
    }

    @Test
    fun `allows Play Store search screen even when suggested blocked apps appear`() {
        val decision = engine.evaluate(
            mode = AppMode.ARMED,
            blockedApps = PresetApps.all,
            foregroundPackage = "com.android.vending",
            windowTexts = listOf("Search apps & games", "Voice search", "Instagram", "TikTok", "Install"),
        )
        assertEquals(EnforcementDecision.Allow, decision)
    }

    @Test
    fun `allows Play Store search results screen with Clear query visible`() {
        val decision = engine.evaluate(
            mode = AppMode.ARMED,
            blockedApps = PresetApps.all,
            foregroundPackage = "com.android.vending",
            windowTexts = listOf("Clear query", "Instagram", "Install"),
        )
        assertEquals(EnforcementDecision.Allow, decision)
    }

    @Test
    fun `allows non-blocked app detail page when blocked app appears under Similar apps`() {
        val decision = engine.evaluate(
            mode = AppMode.ARMED,
            blockedApps = PresetApps.all,
            foregroundPackage = "com.android.vending",
            windowTexts = listOf(
                "WhatsApp Messenger",
                "WhatsApp LLC",
                "4.3",
                "Install",
                "About this app",
                "Similar apps",
                "Instagram",
                "Facebook",
            ),
        )
        assertEquals(EnforcementDecision.Allow, decision)
    }

    @Test
    fun `blocks Samsung Accessibility settings toggle for App Blocker in ARMED mode`() {
        val decision = engine.evaluate(
            mode = AppMode.ARMED,
            blockedApps = emptyList(),
            foregroundPackage = "com.samsung.accessibility",
            windowTexts = listOf("App Blocker Protection", "Use App Blocker", "Turn off"),
        )
        assertTrue(decision is EnforcementDecision.BlockTampering)
    }

    @Test
    fun `blocks Persian Settings deactivate and uninstall screens in ARMED mode`() {
        val decision = engine.evaluate(
            mode = AppMode.ARMED,
            blockedApps = emptyList(),
            foregroundPackage = "com.android.settings",
            windowTexts = listOf("سرپرست دستگاه", "App Blocker Admin", "غیرفعال کردن"),
        )
        assertTrue(decision is EnforcementDecision.BlockTampering)
    }

    @Test
    fun `allows Persian Settings deactivate screen in PREPARATION mode`() {
        val decision = engine.evaluate(
            mode = AppMode.PREPARATION,
            blockedApps = emptyList(),
            foregroundPackage = "com.android.settings",
            windowTexts = listOf("سرپرست دستگاه", "App Blocker Admin", "غیرفعال کردن"),
        )
        assertEquals(EnforcementDecision.Allow, decision)
    }

    @Test
    fun `allows in-place self-update of App Blocker even in ARMED mode`() {
        val decision = engine.evaluate(
            mode = AppMode.ARMED,
            blockedApps = PresetApps.all,
            foregroundPackage = "com.google.android.packageinstaller",
            windowTexts = listOf("App Blocker", "Do you want to update this app?", "Update", "Cancel"),
        )
        assertEquals(EnforcementDecision.Allow, decision)
    }

    @Test
    fun `allows Persian self-update of App Blocker in ARMED mode`() {
        val decision = engine.evaluate(
            mode = AppMode.ARMED,
            blockedApps = PresetApps.all,
            foregroundPackage = "com.google.android.packageinstaller",
            windowTexts = listOf("App Blocker", "به‌روزرسانی", "آیا می‌خواهید این برنامه را به‌روزرسانی کنید؟"),
        )
        assertEquals(EnforcementDecision.Allow, decision)
    }

    @Test
    fun `allows uninstalling a blocked app via package installer`() {
        val decision = engine.evaluate(
            mode = AppMode.ARMED,
            blockedApps = PresetApps.all,
            foregroundPackage = "com.google.android.packageinstaller",
            windowTexts = listOf("Instagram", "Do you want to uninstall this app?", "Cancel", "OK"),
        )
        assertEquals(EnforcementDecision.Allow, decision)
    }

    @Test
    fun `allows uninstalling an unrelated app via package installer`() {
        val decision = engine.evaluate(
            mode = AppMode.ARMED,
            blockedApps = PresetApps.all,
            foregroundPackage = "com.google.android.packageinstaller",
            windowTexts = listOf("Calculator", "Do you want to uninstall this app?", "Uninstall", "Cancel"),
        )
        assertEquals(EnforcementDecision.Allow, decision)
    }

    @Test
    fun `allows browsing Settings Apps list even when App Blocker is listed at the top`() {
        val decision = engine.evaluate(
            mode = AppMode.ARMED,
            blockedApps = PresetApps.all,
            foregroundPackage = "com.android.settings",
            windowTexts = listOf("All apps", "Search apps", "App Blocker", "Calculator", "Uninstall"),
        )
        assertEquals(EnforcementDecision.Allow, decision)
    }

    @Test
    fun `still blocks uninstalling App Blocker itself via package installer in ARMED mode`() {
        val decision = engine.evaluate(
            mode = AppMode.ARMED,
            blockedApps = PresetApps.all,
            foregroundPackage = "com.google.android.packageinstaller",
            windowTexts = listOf("App Blocker", "Do you want to uninstall this app?", "Uninstall", "Cancel"),
        )
        assertTrue(decision is EnforcementDecision.BlockTampering)
    }
}
