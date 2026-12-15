package com.majid.appblocker.di

import android.content.Context
import com.majid.appblocker.data.DeviceProtectedPrefsFactory
import com.majid.appblocker.data.InstalledAppsProvider
import com.majid.appblocker.data.PackageManagerInstalledAppsProvider
import com.majid.appblocker.data.SharedPrefsAppModeRepository
import com.majid.appblocker.data.SharedPrefsBlockListRepository
import com.majid.appblocker.domain.policy.BlockEvaluationEngine
import com.majid.appblocker.domain.repository.AppModeRepository
import com.majid.appblocker.domain.repository.BlockListRepository
import com.majid.appblocker.enforcement.AndroidDevicePolicyController
import com.majid.appblocker.enforcement.AndroidProtectionServiceController
import com.majid.appblocker.enforcement.AndroidProtectionWatchdogScheduler
import com.majid.appblocker.enforcement.AppDisarmCoordinator
import com.majid.appblocker.enforcement.BlockingNavigator
import com.majid.appblocker.enforcement.DefaultAppDisarmCoordinator
import com.majid.appblocker.enforcement.DevicePolicyController
import com.majid.appblocker.enforcement.DevicePolicyEnforcer
import com.majid.appblocker.enforcement.ProtectionServiceController
import com.majid.appblocker.enforcement.ProtectionStatusChecker
import com.majid.appblocker.enforcement.ProtectionStatusProvider
import com.majid.appblocker.enforcement.ProtectionWatchdogScheduler

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    val blockListRepository: BlockListRepository = SharedPrefsBlockListRepository(
        prefs = DeviceProtectedPrefsFactory.open(appContext, SharedPrefsBlockListRepository.PREFS_NAME),
    )

    val appModeRepository: AppModeRepository = SharedPrefsAppModeRepository(
        prefs = DeviceProtectedPrefsFactory.open(appContext, SharedPrefsAppModeRepository.PREFS_NAME),
    )

    val installedAppsProvider: InstalledAppsProvider =
        PackageManagerInstalledAppsProvider(appContext)

    val devicePolicyController: DevicePolicyController =
        AndroidDevicePolicyController(appContext)

    val devicePolicyEnforcer: DevicePolicyEnforcer = devicePolicyController

    val appDisarmCoordinator: AppDisarmCoordinator = DefaultAppDisarmCoordinator(
        appModeRepository = appModeRepository,
        blockListRepository = blockListRepository,
        devicePolicyEnforcer = devicePolicyEnforcer,
    )

    val protectionStatusProvider: ProtectionStatusProvider =
        ProtectionStatusChecker(appContext, devicePolicyController)

    val protectionServiceController: ProtectionServiceController =
        AndroidProtectionServiceController(appContext)

    val watchdogScheduler: ProtectionWatchdogScheduler =
        AndroidProtectionWatchdogScheduler(appContext)

    val blockEvaluationEngine: BlockEvaluationEngine =
        BlockEvaluationEngine(selfPackageName = appContext.packageName)

    val blockingNavigator: BlockingNavigator =
        BlockingNavigator(appContext)
}

object ServiceLocator {
    @Volatile
    private var instance: AppContainer? = null

    fun get(context: Context): AppContainer {
        return instance ?: synchronized(this) {
            instance ?: AppContainer(context.applicationContext).also { instance = it }
        }
    }
}
