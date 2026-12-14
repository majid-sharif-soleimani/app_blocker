package com.majid.appblocker.enforcement

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent
import com.majid.appblocker.di.ServiceLocator
import com.majid.appblocker.domain.model.AppMode

class AppBlockerDeviceAdminReceiver : DeviceAdminReceiver() {

    override fun onEnabled(context: Context, intent: Intent) {
        super.onEnabled(context, intent)
        val container = ServiceLocator.get(context)
        container.devicePolicyEnforcer.syncEnforcement(
            mode = container.appModeRepository.getCurrentMode(),
            blockedApps = container.blockListRepository.getBlockedAppsSnapshot(),
        )
    }

    override fun onDisableRequested(context: Context, intent: Intent): CharSequence {
        val container = ServiceLocator.get(context)
        val mode = container.appModeRepository.getCurrentMode()
        return if (mode == AppMode.ARMED) {
            container.blockingNavigator.showBlockScreen(
                title = "Deactivation Blocked — Armed Mode",
                message = "App Blocker is permanently locked in Armed Mode and cannot be deactivated or uninstalled.",
                targetName = "App Blocker",
            )
            "App Blocker is in Armed Mode and cannot be deactivated."
        } else {
            "Deactivating Device Admin will allow App Blocker to be uninstalled."
        }
    }
}
