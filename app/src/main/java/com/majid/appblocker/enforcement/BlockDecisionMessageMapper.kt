package com.majid.appblocker.enforcement

import com.majid.appblocker.domain.model.EnforcementDecision

data class BlockScreenPayload(
    val title: String,
    val message: String,
    val targetName: String,
)

/**
 * Maps domain [EnforcementDecision]s to user-facing overlay copy (SRP).
 */
object BlockDecisionMessageMapper {

    fun toPayload(decision: EnforcementDecision): BlockScreenPayload? {
        return when (decision) {
            is EnforcementDecision.Allow -> null
            is EnforcementDecision.BlockAppLaunch -> BlockScreenPayload(
                title = "App Blocked",
                message = "${decision.appDisplayName} is permanently on your block list and cannot be opened.",
                targetName = decision.appDisplayName,
            )
            is EnforcementDecision.BlockAppInstallation -> BlockScreenPayload(
                title = "Installation Blocked",
                message = "Installing ${decision.appDisplayName} is permanently blocked by App Blocker.",
                targetName = decision.appDisplayName,
            )
            is EnforcementDecision.BlockTampering -> BlockScreenPayload(
                title = "Action Blocked — Armed Mode",
                message = decision.reason,
                targetName = "App Blocker",
            )
        }
    }
}
