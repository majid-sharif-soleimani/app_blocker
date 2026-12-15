package com.majid.appblocker.enforcement

import com.majid.appblocker.domain.model.AppMode
import com.majid.appblocker.domain.repository.AppModeRepository
import com.majid.appblocker.domain.repository.BlockListRepository

/**
 * Coordinates exiting [AppMode.ARMED] back to [AppMode.PREPARATION] and releasing
 * armed-mode OS-level restrictions.
 */
interface AppDisarmCoordinator {
    /**
     * Disarms the application and syncs device policy enforcement to [AppMode.PREPARATION].
     * @return true if the application was previously in [AppMode.ARMED].
     */
    fun disarm(): Boolean
}

class DefaultAppDisarmCoordinator(
    private val appModeRepository: AppModeRepository,
    private val blockListRepository: BlockListRepository,
    private val devicePolicyEnforcer: DevicePolicyEnforcer,
) : AppDisarmCoordinator {

    override fun disarm(): Boolean {
        val wasArmed = appModeRepository.disarm()
        devicePolicyEnforcer.syncEnforcement(
            mode = AppMode.PREPARATION,
            blockedApps = blockListRepository.getBlockedAppsSnapshot(),
        )
        return wasArmed
    }
}
