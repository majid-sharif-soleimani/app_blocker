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
        container.devicePolicyController.syncEnforcement(
            mode = container.appModeRepository.getCurrentMode(),
            blockedApps = container.blockListRepository.getBlockedAppsSnapshot(),
        )
    }

    override fun onDisableRequested(context: Context, intent: Intent): CharSequence {
        val mode = ServiceLocator.get(context).appModeRepository.getCurrentMode()
        return if (mode == AppMode.ARMED) {
            "App Blocker is in Armed Mode and cannot be deactivated."
        } else {
            "Deactivating Device Admin will allow App Blocker to be uninstalled."
        }
    }
}
