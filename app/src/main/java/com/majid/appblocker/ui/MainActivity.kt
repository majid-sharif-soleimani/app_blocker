package com.majid.appblocker.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.majid.appblocker.BuildConfig
import com.majid.appblocker.di.ServiceLocator
import com.majid.appblocker.ui.theme.AppBlockerTheme

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels {
        val container = ServiceLocator.get(this)
        MainViewModel.Factory(
            blockListRepository = container.blockListRepository,
            appModeRepository = container.appModeRepository,
            installedAppsProvider = container.installedAppsProvider,
            devicePolicyEnforcer = container.devicePolicyEnforcer,
            protectionStatusProvider = container.protectionStatusProvider,
            protectionServiceController = container.protectionServiceController,
            selfPackageName = packageName,
            appVersionLabel = "v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})",
            appDisarmCoordinator = container.appDisarmCoordinator,
        )
    }

    private val notificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) {
        ServiceLocator.get(this).protectionServiceController.ensureRunning()
    }

    private val deviceAdminLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        viewModel.refreshProtectionStatus()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestNotificationPermissionIfNeeded()
        ServiceLocator.get(this).protectionServiceController.ensureRunning()

        setContent {
            AppBlockerTheme {
                val state by viewModel.uiState.collectAsStateWithLifecycle()
                MainScreen(
                    state = state,
                    onAddPresetApp = viewModel::addPresetApp,
                    onLoadInstalledApps = viewModel::loadInstalledApps,
                    onAddInstalledApp = viewModel::addInstalledApp,
                    onAddCustomApp = viewModel::addCustomApp,
                    onClearCustomAppError = viewModel::clearCustomAppError,
                    onDisarm = viewModel::disarm,
                    onDeactivateDeviceAdmin = ::deactivateDeviceAdmin,
                    onClearStatusBanner = viewModel::clearStatusBanner,
                    onOpenAccessibilitySettings = ::openAccessibilitySettings,
                    onRequestDeviceAdmin = ::requestDeviceAdmin,
                    onOpenOverlaySettings = ::openOverlaySettings,
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshProtectionStatus()
    }

    private fun requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val granted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    private fun openAccessibilitySettings() {
        startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
    }

    private fun requestDeviceAdmin() {
        val intent = ServiceLocator.get(this).devicePolicyController.createDeviceAdminIntent()
        deviceAdminLauncher.launch(intent)
    }

    private fun deactivateDeviceAdmin() {
        val deactivated = ServiceLocator.get(this).devicePolicyController.deactivateDeviceAdmin()
        viewModel.notifyDeviceAdminDeactivated(deactivated)
    }

    private fun openOverlaySettings() {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:$packageName"),
        )
        startActivity(intent)
    }
}
