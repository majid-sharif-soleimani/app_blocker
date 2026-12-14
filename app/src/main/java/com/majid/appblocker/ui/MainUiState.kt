package com.majid.appblocker.ui

import com.majid.appblocker.domain.model.BlockedApp
import com.majid.appblocker.domain.model.InstalledAppInfo
import com.majid.appblocker.domain.model.PresetApps
import com.majid.appblocker.domain.model.ProtectionStatus

data class MainUiState(
    val protectionStatus: ProtectionStatus = ProtectionStatus(),
    val presetApps: List<BlockedApp> = PresetApps.all,
    val blockedApps: List<BlockedApp> = emptyList(),
    val installedApps: List<InstalledAppInfo> = emptyList(),
    val isLoadingInstalledApps: Boolean = false,
    val customAppError: String? = null,
    val deviceOwnerAdbCommand: String = "",
    val appVersionLabel: String = "",
    val statusBannerMessage: String? = null,
) {
    fun isAppBlocked(candidate: BlockedApp): Boolean {
        return blockedApps.any { existing ->
            existing.id.equals(candidate.id, ignoreCase = true) ||
                candidate.packageNames.any { pkg -> existing.matchesPackage(pkg) }
        }
    }

    fun isPackageBlocked(packageName: String): Boolean {
        return blockedApps.any { it.matchesPackage(packageName) }
    }
}
