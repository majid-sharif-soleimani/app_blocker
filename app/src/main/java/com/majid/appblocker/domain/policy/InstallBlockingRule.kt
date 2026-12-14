package com.majid.appblocker.domain.policy

import com.majid.appblocker.domain.model.EnforcementDecision

/**
 * Blocks installing listed apps through Android package installers and app stores.
 */
class InstallBlockingRule(
    private val directInstallerPackages: Set<String> = DEFAULT_DIRECT_INSTALLERS,
    private val appStorePackages: Set<String> = DEFAULT_APP_STORES,
    private val installCueKeywords: Set<String> = DEFAULT_INSTALL_CUES,
) : EnforcementRule {

    override fun evaluate(context: EvaluationContext): EnforcementDecision? {
        if (context.blockedApps.isEmpty() || context.normalizedTexts.isEmpty()) return null

        val pkg = context.foregroundPackage
        val isDirectInstaller = pkg in directInstallerPackages || pkg.contains("packageinstaller")
        val isAppStore = pkg in appStorePackages
        if (!isDirectInstaller && !isAppStore) return null

        if (!isDirectInstaller && !TermMatcher.anyTextMatchesAnyTerm(context.normalizedTexts, installCueKeywords)) {
            return null
        }

        val matchedApp = context.blockedApps.firstOrNull { app ->
            TermMatcher.anyTextMatchesAnyTerm(context.normalizedTexts, app.searchableTerms())
        } ?: return null

        return EnforcementDecision.BlockAppInstallation(
            appDisplayName = matchedApp.displayName,
            installerPackageName = pkg,
        )
    }

    companion object {
        val DEFAULT_DIRECT_INSTALLERS = setOf(
            "com.android.packageinstaller",
            "com.google.android.packageinstaller",
            "com.samsung.android.packageinstaller",
            "com.miui.packageinstaller",
            "com.oplus.appdetail",
        )

        val DEFAULT_APP_STORES = setOf(
            "com.android.vending",
            "com.sec.android.app.samsungapps",
            "com.xiaomi.market",
            "com.huawei.appmarket",
            "org.fdroid.fdroid",
            "com.aurora.store",
            "com.amazon.venezia",
            "com.apkpure.aegon",
        )

        val DEFAULT_INSTALL_CUES = setOf(
            "install",
            "installing",
            "download",
            "get",
            "update",
            "open",
            "reinstall",
        )
    }
}
