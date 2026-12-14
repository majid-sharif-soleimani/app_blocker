package com.majid.appblocker.domain.model

sealed interface EnforcementDecision {
    data object Allow : EnforcementDecision

    data class BlockAppLaunch(
        val appDisplayName: String,
        val matchedPackageName: String,
    ) : EnforcementDecision

    data class BlockAppInstallation(
        val appDisplayName: String,
        val installerPackageName: String,
    ) : EnforcementDecision

    data class BlockTampering(
        val reason: String,
    ) : EnforcementDecision
}
