package com.majid.appblocker.enforcement

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.UserManager
import com.majid.appblocker.domain.model.AppMode
import com.majid.appblocker.domain.model.BlockedApp

/**
 * Segregated read-only status interface for Device Policy state (ISP).
 */
interface DevicePolicyInspector {
    fun isDeviceAdminActive(): Boolean
    fun isDeviceOwner(): Boolean
}

/**
 * Segregated enforcement interface for applying OS-level restrictions (ISP).
 */
interface DevicePolicyEnforcer {
    fun syncEnforcement(mode: AppMode, blockedApps: List<BlockedApp>)
    fun getDeviceOwnerAdbCommand(): String
}

/**
 * Full controller interface for components that also launch Device Admin enrollment UI.
 */
interface DevicePolicyController : DevicePolicyInspector, DevicePolicyEnforcer {
    fun createDeviceAdminIntent(): Intent
    fun deactivateDeviceAdmin(): Boolean
}

class AndroidDevicePolicyController(
    context: Context,
) : DevicePolicyController {

    private val appContext = context.applicationContext
    private val devicePolicyManager: DevicePolicyManager =
        appContext.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
    private val adminComponent = ComponentName(appContext, AppBlockerDeviceAdminReceiver::class.java)

    override fun isDeviceAdminActive(): Boolean {
        return devicePolicyManager.isAdminActive(adminComponent)
    }

    override fun isDeviceOwner(): Boolean {
        return devicePolicyManager.isDeviceOwnerApp(appContext.packageName)
    }

    override fun createDeviceAdminIntent(): Intent {
        return Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
            putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, adminComponent)
            putExtra(
                DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                "Required to prevent uninstalling App Blocker while Armed Mode is active.",
            )
        }
    }

    override fun deactivateDeviceAdmin(): Boolean {
        if (!isDeviceAdminActive()) return false
        return runCatching {
            devicePolicyManager.removeActiveAdmin(adminComponent)
            true
        }.getOrDefault(false)
    }

    override fun syncEnforcement(mode: AppMode, blockedApps: List<BlockedApp>) {
        if (!isDeviceOwner()) return

        applySelfProtection(isArmed = mode == AppMode.ARMED)
        suspendAndHideBlockedPackages(blockedApps)
    }

    override fun getDeviceOwnerAdbCommand(): String {
        val component = "${appContext.packageName}/${AppBlockerDeviceAdminReceiver::class.java.name}"
        return "adb shell dpm set-device-owner $component"
    }

    private fun applySelfProtection(isArmed: Boolean) {
        runCatching {
            devicePolicyManager.setUninstallBlocked(adminComponent, appContext.packageName, isArmed)
        }
        runCatching {
            if (isArmed) {
                devicePolicyManager.addUserRestriction(adminComponent, UserManager.DISALLOW_SAFE_BOOT)
                devicePolicyManager.addUserRestriction(adminComponent, UserManager.DISALLOW_APPS_CONTROL)
            } else {
                devicePolicyManager.clearUserRestriction(adminComponent, UserManager.DISALLOW_SAFE_BOOT)
                devicePolicyManager.clearUserRestriction(adminComponent, UserManager.DISALLOW_APPS_CONTROL)
            }
        }
    }

    private fun suspendAndHideBlockedPackages(blockedApps: List<BlockedApp>) {
        val packagesToBlock = blockedApps
            .flatMap { it.packageNames }
            .map { it.trim() }
            .filter { it.isNotEmpty() && it != appContext.packageName }
            .distinct()

        if (packagesToBlock.isEmpty()) return

        runCatching {
            devicePolicyManager.setPackagesSuspended(
                adminComponent,
                packagesToBlock.toTypedArray(),
                true,
            )
        }
        packagesToBlock.forEach { pkg ->
            runCatching {
                devicePolicyManager.setApplicationHidden(adminComponent, pkg, true)
            }
        }
    }
}
