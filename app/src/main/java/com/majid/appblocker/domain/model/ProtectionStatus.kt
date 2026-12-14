package com.majid.appblocker.domain.model

data class ProtectionStatus(
    val mode: AppMode = AppMode.PREPARATION,
    val isAccessibilityEnabled: Boolean = false,
    val isDeviceAdminActive: Boolean = false,
    val isDeviceOwner: Boolean = false,
    val isOverlayPermissionGranted: Boolean = false,
) {
    val isCoreProtectionReady: Boolean
        get() = isAccessibilityEnabled && isDeviceAdminActive
}
