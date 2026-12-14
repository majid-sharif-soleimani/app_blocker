package com.majid.appblocker.enforcement

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import com.majid.appblocker.di.ServiceLocator

/**
 * Bridges Android accessibility events to the pure [com.majid.appblocker.domain.policy.BlockEvaluationEngine]
 * and dispatches blocking actions when a rule triggers.
 */
class AppBlockerAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        val container = ServiceLocator.get(this)
        container.devicePolicyEnforcer.syncEnforcement(
            mode = container.appModeRepository.getCurrentMode(),
            blockedApps = container.blockListRepository.getBlockedAppsSnapshot(),
        )
        container.protectionServiceController.ensureRunning()
        container.watchdogScheduler.schedulePeriodicWatchdog()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val packageName = event.packageName?.toString().orEmpty()
        if (packageName.isEmpty() || packageName == applicationContext.packageName) return

        val container = ServiceLocator.get(this)
        val windowTexts = AccessibilityTextExtractor.extract(event, rootInActiveWindow)
        val decision = container.blockEvaluationEngine.evaluate(
            mode = container.appModeRepository.getCurrentMode(),
            blockedApps = container.blockListRepository.getBlockedAppsSnapshot(),
            foregroundPackage = packageName,
            windowTexts = windowTexts,
        )

        val payload = BlockDecisionMessageMapper.toPayload(decision) ?: return
        performGlobalAction(GLOBAL_ACTION_HOME)
        container.blockingNavigator.showBlockScreen(
            title = payload.title,
            message = payload.message,
            targetName = payload.targetName,
        )
    }

    override fun onInterrupt() {
        // No ongoing speech or feedback to interrupt.
    }
}
