package com.majid.appblocker.enforcement

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.UserManager
import com.majid.appblocker.domain.model.AppMode
import com.majid.appblocker.domain.model.BlockedApp

interface DevicePolicyController {
    fun isDeviceAdminActive(): Boolean
    fun isDeviceOwner(): Boolean
    fun createDeviceAdminIntent(): Intent
    fun syncEnforcement(mode: AppMode, blockedApps: List<BlockedApp>)
    fun getDeviceOwnerAdbCommand(): String
}

class AndroidDevicePolicyController(
    private val context: Context,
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

    override fun syncEnforcement(mode: AppMode, blockedApps: List<BlockedApp>) {
        if (!isDeviceOwner()) return

        val shouldLockUninstall = (mode == AppMode.ARMED)
        runCatching {
            devicePolicyManager.setUninstallBlocked(
                adminComponent,
                appContext.packageName,
                shouldLockUninstall,
            )
        }

        runCatching {
            if (shouldLockUninstall) {
                devicePolicyManager.addUserRestriction(adminComponent, UserManager.DISALLOW_SAFE_BOOT)
            } else {
                devicePolicyManager.clearUserRestriction(adminComponent, UserManager.DISALLOW_SAFE_BOOT)
            }
        }

        val packagesToBlock = blockedApps
            .flatMap { it.packageNames }
            .map { it.trim() }
            .filter { it.isNotEmpty() && it != appContext.packageName }
            .distinct()

        if (packagesToBlock.isNotEmpty()) {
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

    override fun getDeviceOwnerAdbCommand(): String {
        val component = "${appContext.packageName}/${AppBlockerDeviceAdminReceiver::class.java.name}"
        return "adb shell dpm set-device-owner $component"
    }
}
