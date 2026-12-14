package com.majid.appblocker.domain.policy

import com.majid.appblocker.domain.model.AppMode
import com.majid.appblocker.domain.model.BlockedApp
import com.majid.appblocker.domain.model.EnforcementDecision

/**
 * Pure, stateless policy engine that evaluates foreground window context
 * and returns an [EnforcementDecision].
 */
class BlockEvaluationEngine(
    private val selfPackageName: String,
    private val selfAppKeywords: Set<String> = DEFAULT_SELF_KEYWORDS,
) {

    fun evaluate(
        mode: AppMode,
        blockedApps: List<BlockedApp>,
        foregroundPackage: String,
        windowTexts: List<String>,
    ): EnforcementDecision {
        val normalizedPackage = foregroundPackage.trim().lowercase()
        if (normalizedPackage.isEmpty() || normalizedPackage == selfPackageName.lowercase()) {
            return EnforcementDecision.Allow
        }

        // 1. Direct launch of a blocked app
        val directMatch = blockedApps.firstOrNull { it.matchesPackage(normalizedPackage) }
        if (directMatch != null) {
            return EnforcementDecision.BlockAppLaunch(
                appDisplayName = directMatch.displayName,
                matchedPackageName = normalizedPackage,
            )
        }

        val normalizedTexts = windowTexts
            .asSequence()
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }
            .toList()

        // 2. Armed-mode tamper & uninstall protection
        if (mode == AppMode.ARMED && isTamperSensitivePackage(normalizedPackage)) {
            if (isTamperingWithSelf(normalizedTexts)) {
                return EnforcementDecision.BlockTampering(
                    reason = "App Blocker is permanently locked in Armed Mode and cannot be uninstalled or disabled.",
                )
            }
        }

        // 3. Installation blocking in package installers & app stores
        if (blockedApps.isNotEmpty() && isInstallerOrStorePackage(normalizedPackage)) {
            val matchedBlockedApp = findBlockedAppInInstallContext(
                normalizedPackage = normalizedPackage,
                normalizedTexts = normalizedTexts,
                blockedApps = blockedApps,
            )
            if (matchedBlockedApp != null) {
                return EnforcementDecision.BlockAppInstallation(
                    appDisplayName = matchedBlockedApp.displayName,
                    installerPackageName = normalizedPackage,
                )
            }
        }

        return EnforcementDecision.Allow
    }

    private fun isTamperSensitivePackage(packageName: String): Boolean {
        return packageName in SETTINGS_AND_INSTALLER_PACKAGES ||
            packageName.contains("packageinstaller") ||
            packageName.endsWith(".settings")
    }

    private fun isTamperingWithSelf(normalizedTexts: List<String>): Boolean {
        if (normalizedTexts.isEmpty()) return false
        val mentionsSelf = normalizedTexts.any { text ->
            selfAppKeywords.any { keyword -> containsWholeTerm(text, keyword) } ||
                text.contains(selfPackageName.lowercase())
        }
        if (!mentionsSelf) return false

        return normalizedTexts.any { text ->
            TAMPER_ACTION_KEYWORDS.any { action -> containsWholeTerm(text, action) }
        }
    }

    private fun isInstallerOrStorePackage(packageName: String): Boolean {
        return packageName in PACKAGE_INSTALLER_PACKAGES ||
            packageName in APP_STORE_PACKAGES ||
            packageName.contains("packageinstaller")
    }

    private fun findBlockedAppInInstallContext(
        normalizedPackage: String,
        normalizedTexts: List<String>,
        blockedApps: List<BlockedApp>,
    ): BlockedApp? {
        if (normalizedTexts.isEmpty()) return null

        val isDirectInstaller = normalizedPackage in PACKAGE_INSTALLER_PACKAGES ||
            normalizedPackage.contains("packageinstaller")

        // In app stores (like Play Store), require an install/download cue on screen
        // to avoid blocking unrelated browse screens.
        if (!isDirectInstaller) {
            val hasInstallCue = normalizedTexts.any { text ->
                INSTALL_ACTION_KEYWORDS.any { keyword -> containsWholeTerm(text, keyword) }
            }
            if (!hasInstallCue) return null
        }

        return blockedApps.firstOrNull { app ->
            val terms = app.searchableTerms()
            normalizedTexts.any { text ->
                terms.any { term -> containsWholeTerm(text, term) }
            }
        }
    }

    private fun containsWholeTerm(haystack: String, needle: String): Boolean {
        if (needle.isEmpty()) return false
        if (haystack == needle) return true
        if (!haystack.contains(needle)) return false
        val escaped = Regex.escape(needle)
        val regex = Regex("(^|[^a-z0-9])$escaped($|[^a-z0-9])")
        return regex.containsMatchIn(haystack)
    }

    companion object {
        val DEFAULT_SELF_KEYWORDS = setOf(
            "app blocker",
            "app_blocker",
            "app blocker admin",
            "app blocker protection",
        )

        val PACKAGE_INSTALLER_PACKAGES = setOf(
            "com.android.packageinstaller",
            "com.google.android.packageinstaller",
            "com.samsung.android.packageinstaller",
            "com.miui.packageinstaller",
            "com.oplus.appdetail",
        )

        val APP_STORE_PACKAGES = setOf(
            "com.android.vending",
            "com.sec.android.app.samsungapps",
            "com.xiaomi.market",
            "com.huawei.appmarket",
            "org.fdroid.fdroid",
            "com.aurora.store",
            "com.amazon.venezia",
            "com.apkpure.aegon",
        )

        val SETTINGS_AND_INSTALLER_PACKAGES = setOf(
            "com.android.settings",
            "com.miui.securitycenter",
            "com.samsung.android.lool",
            "com.coloros.safecenter",
            "com.oplus.safecenter",
        ) + PACKAGE_INSTALLER_PACKAGES

        val INSTALL_ACTION_KEYWORDS = setOf(
            "install",
            "installing",
            "download",
            "get",
            "update",
            "open",
            "reinstall",
        )

        val TAMPER_ACTION_KEYWORDS = setOf(
            "uninstall",
            "deactivate",
            "force stop",
            "disable",
            "clear data",
            "clear storage",
            "remove",
            "turn off",
            "stop",
            "device admin",
            "accessibility",
        )
    }
}
