package com.majid.appblocker.domain.policy

import com.majid.appblocker.domain.model.AppMode
import com.majid.appblocker.domain.model.EnforcementDecision

/**
 * Blocks uninstall, deactivate, force-stop, clear-data/cache, and accessibility-revocation
 * attempts against App Blocker strictly while [AppMode.ARMED] is active.
 */
class ArmedTamperProtectionRule(
    private val selfPackageName: String,
    private val selfAppKeywords: Set<String> = DEFAULT_SELF_KEYWORDS,
    private val sensitivePackages: Set<String> = DEFAULT_SENSITIVE_PACKAGES,
    private val tamperActionKeywords: Set<String> = DEFAULT_TAMPER_KEYWORDS,
) : EnforcementRule {

    override fun evaluate(context: EvaluationContext): EnforcementDecision? {
        if (context.mode != AppMode.ARMED) return null
        if (!isTamperSensitivePackage(context.foregroundPackage)) return null
        if (!mentionsSelf(context.normalizedTexts)) return null
        if (isSelfUpdateDialog(context)) return null
        if (isGeneralAppsListScreen(context.normalizedTexts)) return null
        if (!TermMatcher.anyTextMatchesAnyTerm(context.normalizedTexts, tamperActionKeywords)) {
            return null
        }

        return EnforcementDecision.BlockTampering(
            reason = "App Blocker is permanently locked in Armed Mode and cannot be deactivated, modified, or uninstalled.",
        )
    }

    private fun isSelfUpdateDialog(context: EvaluationContext): Boolean {
        if (!context.foregroundPackage.contains("packageinstaller")) return false
        val hasUpdateCue = TermMatcher.anyTextMatchesAnyTerm(context.normalizedTexts, SELF_UPDATE_KEYWORDS)
        val hasUninstallCue = TermMatcher.anyTextMatchesAnyTerm(context.normalizedTexts, UNINSTALL_KEYWORDS)
        return hasUpdateCue && !hasUninstallCue
    }

    private fun isGeneralAppsListScreen(normalizedTexts: List<String>): Boolean {
        val hasListCue = normalizedTexts.any { text ->
            APPS_LIST_SCREEN_CUES.any { cue -> text.contains(cue) }
        }
        if (!hasListCue) return false
        val isDeviceAdminOrDeactivate = TermMatcher.anyTextMatchesAnyTerm(
            normalizedTexts,
            DEVICE_ADMIN_PRIORITY_CUES,
        )
        return !isDeviceAdminOrDeactivate
    }

    private fun isTamperSensitivePackage(packageName: String): Boolean {
        return packageName in sensitivePackages ||
            SENSITIVE_PACKAGE_SUBSTRINGS.any { token -> packageName.contains(token) }
    }

    private fun mentionsSelf(normalizedTexts: List<String>): Boolean {
        val lowerSelfPkg = selfPackageName.lowercase()
        return normalizedTexts.any { text ->
            text.contains(lowerSelfPkg) ||
                selfAppKeywords.any { keyword -> TermMatcher.containsWholeTerm(text, keyword) }
        }
    }

    companion object {
        private val APPS_LIST_SCREEN_CUES = setOf(
            "search apps",
            "all apps",
            "recently opened apps",
            "sort by",
            "your apps",
            "جستجوی برنامه‌ها",
            "همه برنامه‌ها",
        )

        private val DEVICE_ADMIN_PRIORITY_CUES = setOf(
            "device admin",
            "deactivate",
            "سرپرست دستگاه",
            "غیرفعال",
        )

        private val SELF_UPDATE_KEYWORDS = setOf(
            "update",
            "install an update",
            "updating",
            "به‌روزرسانی",
            "بروزرسانی",
        )

        private val UNINSTALL_KEYWORDS = setOf(
            "uninstall",
            "حذف نصب",
            "لغو نصب",
        )

        val DEFAULT_SELF_KEYWORDS = setOf(
            "app blocker",
            "app_blocker",
            "app blocker admin",
            "app blocker protection",
        )

        private val SENSITIVE_PACKAGE_SUBSTRINGS = setOf(
            "settings",
            "packageinstaller",
            "accessibility",
            "securitycenter",
            "permissioncontroller",
            "devicepolicy",
        )

        val DEFAULT_SENSITIVE_PACKAGES = setOf(
            "com.android.settings",
            "com.samsung.accessibility",
            "com.miui.securitycenter",
            "com.samsung.android.lool",
            "com.coloros.safecenter",
            "com.oplus.safecenter",
            "com.android.packageinstaller",
            "com.google.android.packageinstaller",
            "com.samsung.android.packageinstaller",
            "com.miui.packageinstaller",
            "com.oplus.appdetail",
        )

        val DEFAULT_TAMPER_KEYWORDS = setOf(
            // English system settings & OEM tamper actions
            "uninstall",
            "deactivate",
            "deactivate app",
            "deactivate this device admin",
            "force stop",
            "disable",
            "clear data",
            "clear all data",
            "clear user data",
            "clear storage",
            "clear cache",
            "storage & cache",
            "storage and cache",
            "manage space",
            "manage storage",
            "delete data",
            "remove",
            "turn off",
            "stop",
            "kill",
            "end task",
            "device admin",
            "accessibility",
            "use app blocker",
            // Persian (Farsi) system settings equivalents
            "غیرفعال",
            "حذف نصب",
            "لغو نصب",
            "توقف اجباری",
            "پاک کردن داده",
            "پاک کردن حافظه",
            "پاک کردن کش",
            "دسترسی‌پذیری",
            "قابلیت دسترسی",
            "سرپرست دستگاه",
            "مدیر دستگاه",
        )
    }
}
