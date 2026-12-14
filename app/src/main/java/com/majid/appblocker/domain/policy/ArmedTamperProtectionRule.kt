package com.majid.appblocker.domain.policy

import com.majid.appblocker.domain.model.AppMode
import com.majid.appblocker.domain.model.EnforcementDecision

/**
 * Blocks uninstall, force-stop, or permission-revocation attempts against App Blocker
 * strictly while [AppMode.ARMED] is active.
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
        if (!TermMatcher.anyTextMatchesAnyTerm(context.normalizedTexts, tamperActionKeywords)) {
            return null
        }

        return EnforcementDecision.BlockTampering(
            reason = "App Blocker is permanently locked in Armed Mode and cannot be uninstalled or disabled.",
        )
    }

    private fun isTamperSensitivePackage(packageName: String): Boolean {
        return packageName in sensitivePackages ||
            packageName.contains("packageinstaller") ||
            packageName.endsWith(".settings")
    }

    private fun mentionsSelf(normalizedTexts: List<String>): Boolean {
        val lowerSelfPkg = selfPackageName.lowercase()
        return normalizedTexts.any { text ->
            text.contains(lowerSelfPkg) ||
                selfAppKeywords.any { keyword -> TermMatcher.containsWholeTerm(text, keyword) }
        }
    }

    companion object {
        val DEFAULT_SELF_KEYWORDS = setOf(
            "app blocker",
            "app_blocker",
            "app blocker admin",
            "app blocker protection",
        )

        val DEFAULT_SENSITIVE_PACKAGES = setOf(
            "com.android.settings",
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
            "uninstall",
            "deactivate",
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
        )
    }
}
