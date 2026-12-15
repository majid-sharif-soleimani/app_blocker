package com.majid.appblocker.domain.repository

import com.majid.appblocker.domain.model.AppMode
import kotlinx.coroutines.flow.StateFlow

/**
 * Repository for [AppMode].
 * In the v9.9.9 disarm build, [disarm] reverts [AppMode.ARMED] back to [AppMode.PREPARATION].
 */
interface AppModeRepository {
    val appMode: StateFlow<AppMode>

    fun getCurrentMode(): AppMode

    suspend fun armPermanently()

    /**
     * Reverts the mode to [AppMode.PREPARATION].
     * @return true if the app was previously in [AppMode.ARMED].
     */
    fun disarm(): Boolean
}
