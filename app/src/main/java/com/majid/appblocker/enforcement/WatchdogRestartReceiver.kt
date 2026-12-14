package com.majid.appblocker.enforcement

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.majid.appblocker.di.ServiceLocator

/**
 * Receives immediate restart alarms triggered when the app task is swiped away
 * or the keep-alive service is terminated.
 */
class WatchdogRestartReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val container = ServiceLocator.get(context)
        container.devicePolicyEnforcer.syncEnforcement(
            mode = container.appModeRepository.getCurrentMode(),
            blockedApps = container.blockListRepository.getBlockedAppsSnapshot(),
        )
        container.protectionServiceController.ensureRunning()
        container.watchdogScheduler.schedulePeriodicWatchdog()
    }

    companion object {
        const val ACTION_RESTART_PROTECTION = "com.majid.appblocker.action.RESTART_PROTECTION"
    }
}
