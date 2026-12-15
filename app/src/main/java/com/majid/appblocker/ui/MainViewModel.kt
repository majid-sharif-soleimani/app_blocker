package com.majid.appblocker.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.majid.appblocker.data.InstalledAppsProvider
import com.majid.appblocker.domain.model.BlockedApp
import com.majid.appblocker.domain.model.InstalledAppInfo
import com.majid.appblocker.domain.policy.AppInputValidator
import com.majid.appblocker.domain.repository.AppModeRepository
import com.majid.appblocker.domain.repository.BlockListRepository
import com.majid.appblocker.enforcement.AppDisarmCoordinator
import com.majid.appblocker.enforcement.DefaultAppDisarmCoordinator
import com.majid.appblocker.enforcement.DevicePolicyEnforcer
import com.majid.appblocker.enforcement.ProtectionServiceController
import com.majid.appblocker.enforcement.ProtectionStatusProvider
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Unidirectional ViewModel depending exclusively on domain and enforcement abstractions (DIP).
 */
class MainViewModel(
    private val blockListRepository: BlockListRepository,
    private val appModeRepository: AppModeRepository,
    private val installedAppsProvider: InstalledAppsProvider,
    private val devicePolicyEnforcer: DevicePolicyEnforcer,
    private val protectionStatusProvider: ProtectionStatusProvider,
    private val protectionServiceController: ProtectionServiceController,
    private val selfPackageName: String,
    private val appVersionLabel: String = "",
    private val appDisarmCoordinator: AppDisarmCoordinator = DefaultAppDisarmCoordinator(
        appModeRepository = appModeRepository,
        blockListRepository = blockListRepository,
        devicePolicyEnforcer = devicePolicyEnforcer,
    ),
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val clock: () -> Long = { System.currentTimeMillis() },
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        MainUiState(
            deviceOwnerAdbCommand = devicePolicyEnforcer.getDeviceOwnerAdbCommand(),
            appVersionLabel = appVersionLabel,
        )
    )
    val uiState: StateFlow<MainUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(
                appModeRepository.appMode,
                blockListRepository.blockedApps,
            ) { mode, blockedApps ->
                mode to blockedApps
            }.collect { (mode, blockedApps) ->
                val status = protectionStatusProvider.getStatus(mode)
                _uiState.update { state ->
                    state.copy(
                        protectionStatus = status,
                        blockedApps = blockedApps,
                    )
                }
            }
        }
        refreshProtectionStatus()
    }

    fun refreshProtectionStatus() {
        val mode = appModeRepository.getCurrentMode()
        val status = protectionStatusProvider.getStatus(mode)
        _uiState.update { it.copy(protectionStatus = status) }
        devicePolicyEnforcer.syncEnforcement(mode, blockListRepository.getBlockedAppsSnapshot())
    }

    fun loadInstalledApps() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingInstalledApps = true) }
            val apps = withContext(ioDispatcher) {
                installedAppsProvider.getLaunchableApps()
            }
            _uiState.update {
                it.copy(
                    installedApps = apps,
                    isLoadingInstalledApps = false,
                )
            }
        }
    }

    fun addPresetApp(preset: BlockedApp) {
        viewModelScope.launch {
            if (blockListRepository.addBlockedApp(preset)) {
                syncEnforcementNow()
                showBanner("${preset.displayName} permanently added to block list.")
            }
        }
    }

    fun addInstalledApp(app: InstalledAppInfo) {
        viewModelScope.launch {
            val blocked = BlockedApp(
                id = "pkg:${app.packageName.lowercase()}",
                displayName = app.displayName,
                packageNames = setOf(app.packageName.lowercase()),
                aliases = setOf(app.displayName.lowercase()),
                isPreset = false,
                addedAtEpochMs = clock(),
            )
            if (blockListRepository.addBlockedApp(blocked)) {
                syncEnforcementNow()
                showBanner("${app.displayName} permanently added to block list.")
            }
        }
    }

    fun addCustomApp(displayName: String, packageName: String, onSuccess: () -> Unit) {
        val validation = AppInputValidator.validateCustomApp(
            rawDisplayName = displayName,
            rawPackageName = packageName,
            selfPackageName = selfPackageName,
            nowEpochMs = clock(),
        )
        when (validation) {
            is AppInputValidator.ValidationResult.Invalid -> {
                _uiState.update { it.copy(customAppError = validation.errorMessage) }
            }
            is AppInputValidator.ValidationResult.Valid -> {
                viewModelScope.launch {
                    val added = blockListRepository.addBlockedApp(validation.blockedApp)
                    if (added) {
                        syncEnforcementNow()
                        _uiState.update {
                            it.copy(
                                customAppError = null,
                                statusBannerMessage = "${validation.blockedApp.displayName} permanently added to block list.",
                            )
                        }
                        onSuccess()
                    } else {
                        _uiState.update {
                            it.copy(customAppError = "This app is already on the block list.")
                        }
                    }
                }
            }
        }
    }

    fun clearCustomAppError() {
        _uiState.update { it.copy(customAppError = null) }
    }

    fun clearStatusBanner() {
        _uiState.update { it.copy(statusBannerMessage = null) }
    }

    fun armPermanently() {
        viewModelScope.launch {
            appModeRepository.armPermanently()
            syncEnforcementNow()
            showBanner("Armed Mode activated permanently. App Blocker can no longer be uninstalled.")
        }
    }

    fun disarm() {
        viewModelScope.launch {
            val wasArmed = appDisarmCoordinator.disarm()
            refreshProtectionStatus()
            val message = if (wasArmed) {
                "Armed Mode deactivated. App Blocker is now in Preparation Mode."
            } else {
                "App Blocker is in Preparation Mode and Armed Mode restrictions are cleared."
            }
            showBanner(message)
        }
    }

    fun notifyDeviceAdminDeactivated(deactivated: Boolean) {
        refreshProtectionStatus()
        if (deactivated) {
            showBanner("Device Administrator deactivated. You can now uninstall App Blocker.")
        } else {
            showBanner("Device Administrator could not be deactivated automatically.")
        }
    }

    private fun syncEnforcementNow() {
        devicePolicyEnforcer.syncEnforcement(
            mode = appModeRepository.getCurrentMode(),
            blockedApps = blockListRepository.getBlockedAppsSnapshot(),
        )
        protectionServiceController.ensureRunning()
    }

    private fun showBanner(message: String) {
        _uiState.update { it.copy(statusBannerMessage = message) }
    }

    class Factory(
        private val blockListRepository: BlockListRepository,
        private val appModeRepository: AppModeRepository,
        private val installedAppsProvider: InstalledAppsProvider,
        private val devicePolicyEnforcer: DevicePolicyEnforcer,
        private val protectionStatusProvider: ProtectionStatusProvider,
        private val protectionServiceController: ProtectionServiceController,
        private val selfPackageName: String,
        private val appVersionLabel: String,
        private val appDisarmCoordinator: AppDisarmCoordinator,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(
                blockListRepository = blockListRepository,
                appModeRepository = appModeRepository,
                installedAppsProvider = installedAppsProvider,
                devicePolicyEnforcer = devicePolicyEnforcer,
                protectionStatusProvider = protectionStatusProvider,
                protectionServiceController = protectionServiceController,
                selfPackageName = selfPackageName,
                appVersionLabel = appVersionLabel,
                appDisarmCoordinator = appDisarmCoordinator,
            ) as T
        }
    }
}
