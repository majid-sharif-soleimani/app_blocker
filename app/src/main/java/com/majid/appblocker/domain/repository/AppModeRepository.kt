package com.majid.appblocker.domain.repository

import com.majid.appblocker.domain.model.AppMode
import kotlinx.coroutines.flow.StateFlow

/**
 * Monotonic repository for [AppMode].
 * Transitioning to [AppMode.ARMED] is strictly one-way; no disarm operation exists.
 */
interface AppModeRepository {
    val appMode: StateFlow<AppMode>

    fun getCurrentMode(): AppMode

    suspend fun armPermanently()
}
