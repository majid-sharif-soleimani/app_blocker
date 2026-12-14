package com.majid.appblocker.domain.policy

import com.majid.appblocker.domain.model.AppMode
import com.majid.appblocker.domain.model.BlockedApp
import com.majid.appblocker.domain.model.EnforcementDecision

/**
 * Pure, composable policy engine that evaluates an ordered list of [EnforcementRule]s.
 * Open for extension (inject new rules) and closed for modification (OCP).
 */
class BlockEvaluationEngine(
    private val selfPackageName: String,
    private val rules: List<EnforcementRule> = defaultRules(selfPackageName),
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

        val normalizedTexts = windowTexts
            .asSequence()
            .map { it.trim().lowercase() }
            .filter { it.isNotEmpty() }
            .toList()

        val context = EvaluationContext(
            mode = mode,
            blockedApps = blockedApps,
            foregroundPackage = normalizedPackage,
            normalizedTexts = normalizedTexts,
        )

        return rules.firstNotNullOfOrNull { rule -> rule.evaluate(context) }
            ?: EnforcementDecision.Allow
    }

    companion object {
        fun defaultRules(selfPackageName: String): List<EnforcementRule> = listOf(
            DirectLaunchBlockRule(),
            ArmedTamperProtectionRule(selfPackageName = selfPackageName),
            InstallBlockingRule(),
        )
    }
}
