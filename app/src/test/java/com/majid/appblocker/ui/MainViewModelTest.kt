package com.majid.appblocker.ui

import com.majid.appblocker.data.InstalledAppsProvider
import com.majid.appblocker.domain.model.AppMode
import com.majid.appblocker.domain.model.BlockedApp
import com.majid.appblocker.domain.model.InstalledAppInfo
import com.majid.appblocker.domain.model.PresetApps
import com.majid.appblocker.domain.model.ProtectionStatus
import com.majid.appblocker.domain.repository.AppModeRepository
import com.majid.appblocker.domain.repository.BlockListRepository
import com.majid.appblocker.enforcement.DevicePolicyEnforcer
import com.majid.appblocker.enforcement.ProtectionServiceController
import com.majid.appblocker.enforcement.ProtectionStatusProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `adding preset app updates state and syncs enforcement`() = runTest(testDispatcher) {
        val blockRepo = FakeBlockListRepository()
        val modeRepo = FakeAppModeRepository()
        val enforcer = FakeDevicePolicyEnforcer()
        val serviceController = FakeProtectionServiceController()

        val viewModel = MainViewModel(
            blockListRepository = blockRepo,
            appModeRepository = modeRepo,
            installedAppsProvider = FakeInstalledAppsProvider(),
            devicePolicyEnforcer = enforcer,
            protectionStatusProvider = FakeProtectionStatusProvider(),
            protectionServiceController = serviceController,
            selfPackageName = "com.majid.appblocker",
            appVersionLabel = "v1.0.5 (Build 5)",
            ioDispatcher = testDispatcher,
            clock = { 1000L },
        )

        assertEquals("v1.0.5 (Build 5)", viewModel.uiState.value.appVersionLabel)
        viewModel.addPresetApp(PresetApps.instagram)
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isAppBlocked(PresetApps.instagram))
        assertTrue(enforcer.syncCallCount >= 2)
        assertEquals(1, serviceController.ensureRunningCount)
    }

    @Test
    fun `armPermanently transitions mode to ARMED and syncs`() = runTest(testDispatcher) {
        val modeRepo = FakeAppModeRepository()
        val enforcer = FakeDevicePolicyEnforcer()

        val viewModel = MainViewModel(
            blockListRepository = FakeBlockListRepository(),
            appModeRepository = modeRepo,
            installedAppsProvider = FakeInstalledAppsProvider(),
            devicePolicyEnforcer = enforcer,
            protectionStatusProvider = FakeProtectionStatusProvider(),
            protectionServiceController = FakeProtectionServiceController(),
            selfPackageName = "com.majid.appblocker",
            ioDispatcher = testDispatcher,
        )

        assertEquals(AppMode.PREPARATION, viewModel.uiState.value.protectionStatus.mode)

        viewModel.armPermanently()
        advanceUntilIdle()

        assertEquals(AppMode.ARMED, viewModel.uiState.value.protectionStatus.mode)
        assertEquals(AppMode.ARMED, enforcer.lastSyncedMode)
    }

    @Test
    fun `disarm transitions mode from ARMED to PREPARATION and syncs enforcement`() = runTest(testDispatcher) {
        val modeRepo = FakeAppModeRepository(initialMode = AppMode.ARMED)
        val enforcer = FakeDevicePolicyEnforcer()

        val viewModel = MainViewModel(
            blockListRepository = FakeBlockListRepository(),
            appModeRepository = modeRepo,
            installedAppsProvider = FakeInstalledAppsProvider(),
            devicePolicyEnforcer = enforcer,
            protectionStatusProvider = FakeProtectionStatusProvider(),
            protectionServiceController = FakeProtectionServiceController(),
            selfPackageName = "com.majid.appblocker",
            appVersionLabel = "v9.9.9 (Build 90909001)",
            ioDispatcher = testDispatcher,
        )

        assertEquals(AppMode.ARMED, viewModel.uiState.value.protectionStatus.mode)

        viewModel.disarm()
        advanceUntilIdle()

        assertEquals(AppMode.PREPARATION, viewModel.uiState.value.protectionStatus.mode)
        assertEquals(AppMode.PREPARATION, enforcer.lastSyncedMode)
        assertNotNull(viewModel.uiState.value.statusBannerMessage)
    }

    @Test
    fun `addCustomApp rejects invalid input and accepts valid input`() = runTest(testDispatcher) {
        val viewModel = MainViewModel(
            blockListRepository = FakeBlockListRepository(),
            appModeRepository = FakeAppModeRepository(),
            installedAppsProvider = FakeInstalledAppsProvider(),
            devicePolicyEnforcer = FakeDevicePolicyEnforcer(),
            protectionStatusProvider = FakeProtectionStatusProvider(),
            protectionServiceController = FakeProtectionServiceController(),
            selfPackageName = "com.majid.appblocker",
            ioDispatcher = testDispatcher,
            clock = { 2000L },
        )

        var successCalled = false
        viewModel.addCustomApp("", "bad_pkg") { successCalled = true }
        advanceUntilIdle()
        assertNotNull(viewModel.uiState.value.customAppError)
        assertTrue(!successCalled)

        viewModel.addCustomApp("X", "com.twitter.android") { successCalled = true }
        advanceUntilIdle()
        assertNull(viewModel.uiState.value.customAppError)
        assertTrue(successCalled)
        assertTrue(viewModel.uiState.value.isPackageBlocked("com.twitter.android"))
    }

    private class FakeBlockListRepository : BlockListRepository {
        private val _apps = MutableStateFlow<List<BlockedApp>>(emptyList())
        override val blockedApps: StateFlow<List<BlockedApp>> = _apps.asStateFlow()
        override fun getBlockedAppsSnapshot(): List<BlockedApp> = _apps.value
        override suspend fun addBlockedApp(app: BlockedApp): Boolean {
            if (_apps.value.any { it.id == app.id }) return false
            _apps.value = _apps.value + app
            return true
        }
    }

    private class FakeAppModeRepository(
        initialMode: AppMode = AppMode.PREPARATION,
    ) : AppModeRepository {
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

    private class FakeInstalledAppsProvider : InstalledAppsProvider {
        override fun getLaunchableApps(): List<InstalledAppInfo> = emptyList()
    }

    private class FakeDevicePolicyEnforcer : DevicePolicyEnforcer {
        var syncCallCount = 0
        var lastSyncedMode: AppMode? = null
        override fun syncEnforcement(mode: AppMode, blockedApps: List<BlockedApp>) {
            syncCallCount++
            lastSyncedMode = mode
        }
        override fun getDeviceOwnerAdbCommand(): String = "adb shell dpm set-device-owner test"
    }

    private class FakeProtectionStatusProvider : ProtectionStatusProvider {
        override fun getStatus(mode: AppMode): ProtectionStatus = ProtectionStatus(mode = mode)
    }

    private class FakeProtectionServiceController : ProtectionServiceController {
        var ensureRunningCount = 0
        override fun ensureRunning() {
            ensureRunningCount++
        }
    }
}
