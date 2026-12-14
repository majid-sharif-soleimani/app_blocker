package com.majid.appblocker.enforcement

import android.app.job.JobParameters
import android.app.job.JobService
import com.majid.appblocker.di.ServiceLocator

/**
 * Periodic system-scheduled watchdog that revives protection services
 * if the OS or an OEM battery manager terminated the app process.
 */
class ProtectionWatchdogJobService : JobService() {

    override fun onStartJob(params: JobParameters?): Boolean {
        val container = ServiceLocator.get(this)
        container.devicePolicyEnforcer.syncEnforcement(
            mode = container.appModeRepository.getCurrentMode(),
            blockedApps = container.blockListRepository.getBlockedAppsSnapshot(),
        )
        container.protectionServiceController.ensureRunning()
        return false
    }

    override fun onStopJob(params: JobParameters?): Boolean = false
}
