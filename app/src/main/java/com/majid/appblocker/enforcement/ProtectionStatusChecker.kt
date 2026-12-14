package com.majid.appblocker.enforcement

import android.content.ComponentName
import android.content.Context
import android.provider.Settings
import com.majid.appblocker.domain.model.AppMode
import com.majid.appblocker.domain.model.ProtectionStatus

/**
 * Abstraction for querying current device protection status (DIP).
 */
interface ProtectionStatusProvider {
    fun getStatus(mode: AppMode): ProtectionStatus
}

class ProtectionStatusChecker(
    private val context: Context,
    private val devicePolicyInspector: DevicePolicyInspector,
) : ProtectionStatusProvider {

    override fun getStatus(mode: AppMode): ProtectionStatus {
        return ProtectionStatus(
            mode = mode,
            isAccessibilityEnabled = isAccessibilityServiceEnabled(),
            isDeviceAdminActive = devicePolicyInspector.isDeviceAdminActive(),
            isDeviceOwner = devicePolicyInspector.isDeviceOwner(),
            isOverlayPermissionGranted = Settings.canDrawOverlays(context),
        )
    }

    private fun isAccessibilityServiceEnabled(): Boolean {
        val expectedComponent = ComponentName(context, AppBlockerAccessibilityService::class.java)
            .flattenToString()
        val enabledServices = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
        ) ?: return false

        return enabledServices
            .split(':')
            .any { entry ->
                entry.equals(expectedComponent, ignoreCase = true) ||
                    entry.endsWith("/${AppBlockerAccessibilityService::class.java.name}", ignoreCase = true) ||
                    entry.endsWith("/.${AppBlockerAccessibilityService::class.java.simpleName}", ignoreCase = true)
            }
    }
}
