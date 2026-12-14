package com.majid.appblocker.enforcement

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.majid.appblocker.di.ServiceLocator

/**
 * Restarts protection on device boot / package update and immediately enforces
 * blocking if a restricted package is installed.
 */
class BootAndPackageReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val container = ServiceLocator.get(context)

        when (action) {
            Intent.ACTION_LOCKED_BOOT_COMPLETED,
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            -> {
                container.devicePolicyEnforcer.syncEnforcement(
                    mode = container.appModeRepository.getCurrentMode(),
                    blockedApps = container.blockListRepository.getBlockedAppsSnapshot(),
                )
                container.protectionServiceController.ensureRunning()
                container.watchdogScheduler.schedulePeriodicWatchdog()
            }

            Intent.ACTION_PACKAGE_ADDED -> {
                val installedPackage = intent.data?.schemeSpecificPart ?: return
                val blockedApps = container.blockListRepository.getBlockedAppsSnapshot()
                val matched = blockedApps.firstOrNull { it.matchesPackage(installedPackage) }
                if (matched != null) {
                    container.devicePolicyEnforcer.syncEnforcement(
                        mode = container.appModeRepository.getCurrentMode(),
                        blockedApps = blockedApps,
                    )
                    container.blockingNavigator.showBlockScreen(
                        title = "Blocked App Detected",
                        message = "${matched.displayName} is on your permanent block list and has been blocked.",
                        targetName = matched.displayName,
                    )
                }
            }
        }
    }
}
