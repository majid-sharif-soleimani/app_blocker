package com.majid.appblocker.domain.policy

import com.majid.appblocker.domain.model.AppMode
import com.majid.appblocker.domain.model.BlockedApp
import com.majid.appblocker.domain.model.EnforcementDecision

/**
 * Immutable snapshot of foreground window context evaluated by [EnforcementRule]s.
 */
data class EvaluationContext(
    val mode: AppMode,
    val blockedApps: List<BlockedApp>,
    val foregroundPackage: String,
    val normalizedTexts: List<String>,
)

/**
 * Strategy contract for individual blocking/protection rules (OCP & SRP).
 * Return a non-null [EnforcementDecision] to enforce a block, or null to pass to the next rule.
 */
fun interface EnforcementRule {
    fun evaluate(context: EvaluationContext): EnforcementDecision?
}
