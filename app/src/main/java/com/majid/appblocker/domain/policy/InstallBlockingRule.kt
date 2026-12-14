package com.majid.appblocker.domain.policy

import com.majid.appblocker.domain.model.EnforcementDecision

/**
 * Blocks installing listed apps through Android package installers and app stores.
 *
 * For app stores (like Google Play), this rule intentionally avoids blocking
 * search, browse, or home screens, and only triggers on an app's detail/install page
 * where the blocked app appears in the primary header alongside an install button.
 */
class InstallBlockingRule(
    private val directInstallerPackages: Set<String> = DEFAULT_DIRECT_INSTALLERS,
    private val appStorePackages: Set<String> = DEFAULT_APP_STORES,
    private val exactInstallButtons: Set<String> = DEFAULT_EXACT_INSTALL_BUTTONS,
    private val storeSearchCues: Set<String> = DEFAULT_STORE_SEARCH_CUES,
) : EnforcementRule {

    override fun evaluate(context: EvaluationContext): EnforcementDecision? {
        if (context.blockedApps.isEmpty() || context.normalizedTexts.isEmpty()) return null

        val pkg = context.foregroundPackage
        val isDirectInstaller = pkg in directInstallerPackages || pkg.contains("packageinstaller")
        val isAppStore = pkg in appStorePackages
        if (!isDirectInstaller && !isAppStore) return null

        if (isDirectInstaller) {
            // Never block uninstalling apps (including uninstalling a blocked app);
            // only block install/update dialogs for blocked apps.
            if (isUninstallDialog(context.normalizedTexts)) {
                return null
            }
            if (!TermMatcher.anyTextMatchesAnyTerm(context.normalizedTexts, DIRECT_INSTALLER_CUES)) {
                return null
            }
            return matchBlockedApp(context.normalizedTexts, context.blockedApps, pkg)
        }

        // App store context: never block search, browse, or home screens.
        if (isStoreSearchOrBrowseScreen(context.normalizedTexts)) {
            return null
        }

        // Require an exact install/installing button on the app's detail screen.
        val hasInstallButton = context.normalizedTexts.any { text ->
            text in exactInstallButtons
        }
        if (!hasInstallButton) {
            return null
        }

        // Only inspect the primary header region (before "Similar apps" recommendations)
        // so unrelated apps showing a blocked app in recommendations are not falsely blocked.
        val primaryHeaderTexts = extractPrimaryHeaderTexts(context.normalizedTexts)
        return matchBlockedApp(primaryHeaderTexts, context.blockedApps, pkg)
    }

    private fun isUninstallDialog(normalizedTexts: List<String>): Boolean {
        return TermMatcher.anyTextMatchesAnyTerm(normalizedTexts, UNINSTALL_DIALOG_CUES)
    }

    private fun isStoreSearchOrBrowseScreen(normalizedTexts: List<String>): Boolean {
        return normalizedTexts.any { text ->
            storeSearchCues.any { cue -> text.contains(cue) }
        }
    }

    private fun extractPrimaryHeaderTexts(normalizedTexts: List<String>): List<String> {
        val header = ArrayList<String>(PRIMARY_HEADER_MAX_ITEMS)
        for (text in normalizedTexts) {
            if (RECOMMENDATION_SECTION_CUES.any { cue -> text.contains(cue) }) {
                break
            }
            header.add(text)
            if (header.size >= PRIMARY_HEADER_MAX_ITEMS) {
                break
            }
        }
        return header
    }

    private fun matchBlockedApp(
        candidateTexts: List<String>,
        blockedApps: List<com.majid.appblocker.domain.model.BlockedApp>,
        installerPackage: String,
    ): EnforcementDecision? {
        val matchedApp = blockedApps.firstOrNull { app ->
            TermMatcher.anyTextMatchesAnyTerm(candidateTexts, app.searchableTerms())
        } ?: return null

        return EnforcementDecision.BlockAppInstallation(
            appDisplayName = matchedApp.displayName,
            installerPackageName = installerPackage,
        )
    }

    companion object {
        private const val PRIMARY_HEADER_MAX_ITEMS = 12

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

        private val DIRECT_INSTALLER_CUES = setOf(
            "install",
            "installing",
            "update",
            "updating",
            "نصب",
            "به‌روزرسانی",
            "بروزرسانی",
        )

        private val UNINSTALL_DIALOG_CUES = setOf(
            "uninstall",
            "uninstalling",
            "حذف نصب",
            "لغو نصب",
        )

        val DEFAULT_EXACT_INSTALL_BUTTONS = setOf(
            "install",
            "installing",
            "installing...",
            "reinstall",
            "pending",
            "pending...",
        )

        val DEFAULT_STORE_SEARCH_CUES = setOf(
            "search apps & games",
            "search for apps & games",
            "search apps",
            "voice search",
            "clear query",
            "trending searches",
            "recent searches",
            "for you",
            "top charts",
        )

        private val RECOMMENDATION_SECTION_CUES = setOf(
            "similar apps",
            "you might also like",
            "suggested for you",
            "related to this app",
            "more by ",
        )
    }
}
