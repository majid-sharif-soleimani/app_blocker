package com.majid.appblocker.data

import android.content.SharedPreferences
import com.majid.appblocker.domain.model.AppMode
import com.majid.appblocker.domain.repository.AppModeRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * SharedPreferences implementation of [AppModeRepository].
 * In the v9.9.9 disarm build, supports reverting [AppMode.ARMED] back to [AppMode.PREPARATION].
 */
class SharedPrefsAppModeRepository(
    private val prefs: SharedPreferences,
) : AppModeRepository {

    private val lock = Any()
    private val _appMode = MutableStateFlow(loadMode())
    override val appMode: StateFlow<AppMode> = _appMode.asStateFlow()

    override fun getCurrentMode(): AppMode = _appMode.value

    override suspend fun armPermanently() {
        synchronized(lock) {
            if (_appMode.value == AppMode.ARMED) return
            prefs.edit().putBoolean(KEY_IS_ARMED, true).commit()
            _appMode.value = AppMode.ARMED
        }
    }

    override fun disarm(): Boolean {
        synchronized(lock) {
            val wasArmed = _appMode.value == AppMode.ARMED || prefs.getBoolean(KEY_IS_ARMED, false)
            prefs.edit().putBoolean(KEY_IS_ARMED, false).commit()
            _appMode.value = AppMode.PREPARATION
            return wasArmed
        }
    }

    private fun loadMode(): AppMode {
        return if (prefs.getBoolean(KEY_IS_ARMED, false)) {
            AppMode.ARMED
        } else {
            AppMode.PREPARATION
        }
    }

    companion object {
        const val PREFS_NAME = "app_blocker_mode_prefs"
        private const val KEY_IS_ARMED = "is_armed_permanently"
    }
}
