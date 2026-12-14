package com.majid.appblocker.data

import android.content.SharedPreferences
import com.majid.appblocker.domain.model.BlockedApp
import com.majid.appblocker.domain.repository.BlockListRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Append-only SharedPreferences implementation of [BlockListRepository].
 * Entries can only be appended, never removed.
 */
class SharedPrefsBlockListRepository(
    private val prefs: SharedPreferences,
    private val clock: () -> Long = { System.currentTimeMillis() },
) : BlockListRepository {

    private val lock = Any()
    private val _blockedApps = MutableStateFlow(loadFromPrefs())
    override val blockedApps: StateFlow<List<BlockedApp>> = _blockedApps.asStateFlow()

    override fun getBlockedAppsSnapshot(): List<BlockedApp> = _blockedApps.value

    override suspend fun addBlockedApp(app: BlockedApp): Boolean {
        synchronized(lock) {
            val current = _blockedApps.value
            val alreadyExists = current.any { existing ->
                existing.id.equals(app.id, ignoreCase = true) ||
                    (app.packageNames.isNotEmpty() &&
                        app.packageNames.any { pkg -> existing.matchesPackage(pkg) })
            }
            if (alreadyExists) {
                return false
            }

            val timestamped = if (app.addedAtEpochMs > 0L) app else app.copy(addedAtEpochMs = clock())
            val updated = current + timestamped
            prefs.edit().putString(KEY_BLOCKED_APPS_JSON, BlockedAppJsonCodec.encode(updated)).commit()
            _blockedApps.value = updated
            return true
        }
    }

    private fun loadFromPrefs(): List<BlockedApp> {
        return BlockedAppJsonCodec.decode(prefs.getString(KEY_BLOCKED_APPS_JSON, null))
    }

    companion object {
        const val PREFS_NAME = "app_blocker_list_prefs"
        private const val KEY_BLOCKED_APPS_JSON = "blocked_apps_json"
    }
}
