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
import com.majid.appblocker.enforcement.DevicePolicyController
import com.majid.appblocker.enforcement.ProtectionStatusChecker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainViewModel(
    private val blockListRepository: BlockListRepository,
    private val appModeRepository: AppModeRepository,
    private val installedAppsProvider: InstalledAppsProvider,
    private val devicePolicyController: DevicePolicyController,
    private val protectionStatusChecker: ProtectionStatusChecker,
    private val selfPackageName: String,
    private val onStateSynced: () -> Unit = {},
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        MainUiState(
            deviceOwnerAdbCommand = devicePolicyController.getDeviceOwnerAdbCommand(),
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
                val status = protectionStatusChecker.getStatus(mode)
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
        val status = protectionStatusChecker.getStatus(mode)
        _uiState.update { it.copy(protectionStatus = status) }
        devicePolicyController.syncEnforcement(mode, blockListRepository.getBlockedAppsSnapshot())
    }

    fun loadInstalledApps() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoadingInstalledApps = true) }
            val apps = withContext(Dispatchers.IO) {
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
            val added = blockListRepository.addBlockedApp(preset)
            if (added) {
                syncEnforcementNow()
                _uiState.update {
                    it.copy(statusBannerMessage = "${preset.displayName} permanently added to block list.")
                }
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
            )
            val added = blockListRepository.addBlockedApp(blocked)
            if (added) {
                syncEnforcementNow()
                _uiState.update {
                    it.copy(statusBannerMessage = "${app.displayName} permanently added to block list.")
                }
            }
        }
    }

    fun addCustomApp(displayName: String, packageName: String, onSuccess: () -> Unit) {
        val validation = AppInputValidator.validateCustomApp(
            rawDisplayName = displayName,
            rawPackageName = packageName,
            selfPackageName = selfPackageName,
            nowEpochMs = System.currentTimeMillis(),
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
            _uiState.update {
                it.copy(statusBannerMessage = "Armed Mode activated permanently. App Blocker can no longer be uninstalled.")
            }
        }
    }

    private fun syncEnforcementNow() {
        devicePolicyController.syncEnforcement(
            mode = appModeRepository.getCurrentMode(),
            blockedApps = blockListRepository.getBlockedAppsSnapshot(),
        )
        onStateSynced()
    }

    class Factory(
        private val blockListRepository: BlockListRepository,
        private val appModeRepository: AppModeRepository,
        private val installedAppsProvider: InstalledAppsProvider,
        private val devicePolicyController: DevicePolicyController,
        private val protectionStatusChecker: ProtectionStatusChecker,
        private val selfPackageName: String,
        private val onStateSynced: () -> Unit,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(
                blockListRepository = blockListRepository,
                appModeRepository = appModeRepository,
                installedAppsProvider = installedAppsProvider,
                devicePolicyController = devicePolicyController,
                protectionStatusChecker = protectionStatusChecker,
                selfPackageName = selfPackageName,
                onStateSynced = onStateSynced,
            ) as T
        }
    }
}
