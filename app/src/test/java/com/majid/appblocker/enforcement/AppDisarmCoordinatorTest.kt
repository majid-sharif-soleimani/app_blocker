package com.majid.appblocker.enforcement

import com.majid.appblocker.domain.model.AppMode
import com.majid.appblocker.domain.model.BlockedApp
import com.majid.appblocker.domain.model.PresetApps
import com.majid.appblocker.domain.repository.AppModeRepository
import com.majid.appblocker.domain.repository.BlockListRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppDisarmCoordinatorTest {

    @Test
    fun `disarm exits ARMED mode and syncs PREPARATION enforcement`() {
        val modeRepo = FakeModeRepo(AppMode.ARMED)
        val blockRepo = FakeBlockRepo(listOf(PresetApps.instagram))
        val enforcer = RecordingEnforcer()
        val coordinator = DefaultAppDisarmCoordinator(modeRepo, blockRepo, enforcer)

        val wasArmed = coordinator.disarm()

        assertTrue(wasArmed)
        assertEquals(AppMode.PREPARATION, modeRepo.getCurrentMode())
        assertEquals(AppMode.PREPARATION, enforcer.lastMode)
        assertEquals(listOf(PresetApps.instagram), enforcer.lastBlockedApps)
    }

    @Test
    fun `disarm returns false when already in PREPARATION mode and still syncs`() {
        val modeRepo = FakeModeRepo(AppMode.PREPARATION)
        val blockRepo = FakeBlockRepo(emptyList())
        val enforcer = RecordingEnforcer()
        val coordinator = DefaultAppDisarmCoordinator(modeRepo, blockRepo, enforcer)

        val wasArmed = coordinator.disarm()

        assertFalse(wasArmed)
        assertEquals(AppMode.PREPARATION, modeRepo.getCurrentMode())
        assertEquals(AppMode.PREPARATION, enforcer.lastMode)
    }

    private class FakeModeRepo(initialMode: AppMode) : AppModeRepository {
        private val _mode = MutableStateFlow(initialMode)
        override val appMode: StateFlow<AppMode> = _mode.asStateFlow()
        override fun getCurrentMode(): AppMode = _mode.value
        override suspend fun armPermanently() {
            _mode.value = AppMode.ARMED
        }
        override fun disarm(): Boolean {
            val wasArmed = _mode.value == AppMode.ARMED
            _mode.value = AppMode.PREPARATION
            return wasArmed
        }
    }

    private class FakeBlockRepo(initial: List<BlockedApp>) : BlockListRepository {
        private val _apps = MutableStateFlow(initial)
        override val blockedApps: StateFlow<List<BlockedApp>> = _apps.asStateFlow()
        override fun getBlockedAppsSnapshot(): List<BlockedApp> = _apps.value
        override suspend fun addBlockedApp(app: BlockedApp): Boolean = false
    }

    private class RecordingEnforcer : DevicePolicyEnforcer {
        var lastMode: AppMode? = null
        var lastBlockedApps: List<BlockedApp> = emptyList()
        override fun syncEnforcement(mode: AppMode, blockedApps: List<BlockedApp>) {
            lastMode = mode
            lastBlockedApps = blockedApps
        }
        override fun getDeviceOwnerAdbCommand(): String = "adb"
    }
}
