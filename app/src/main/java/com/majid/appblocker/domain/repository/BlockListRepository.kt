package com.majid.appblocker.domain.repository

import com.majid.appblocker.domain.model.BlockedApp
import kotlinx.coroutines.flow.StateFlow

/**
 * Append-only repository for permanently blocked apps.
 * Removal or clearing operations are intentionally omitted by design.
 */
interface BlockListRepository {
    val blockedApps: StateFlow<List<BlockedApp>>

    fun getBlockedAppsSnapshot(): List<BlockedApp>

    /**
     * Permanently adds [app] to the block list if not already present.
     * @return true if a new entry was added, false if already blocked.
     */
    suspend fun addBlockedApp(app: BlockedApp): Boolean
}
