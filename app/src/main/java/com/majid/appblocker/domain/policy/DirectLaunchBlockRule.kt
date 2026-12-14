package com.majid.appblocker.domain.policy

import com.majid.appblocker.domain.model.EnforcementDecision

/**
 * Blocks direct foreground launches of any app on the permanent block list.
 */
class DirectLaunchBlockRule : EnforcementRule {

    override fun evaluate(context: EvaluationContext): EnforcementDecision? {
        val matchedApp = context.blockedApps.firstOrNull { app ->
            app.matchesPackage(context.foregroundPackage)
        } ?: return null

        return EnforcementDecision.BlockAppLaunch(
            appDisplayName = matchedApp.displayName,
            matchedPackageName = context.foregroundPackage,
        )
    }
}
