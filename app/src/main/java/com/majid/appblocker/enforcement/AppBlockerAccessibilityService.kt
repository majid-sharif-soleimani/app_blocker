package com.majid.appblocker.enforcement

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.majid.appblocker.di.ServiceLocator
import com.majid.appblocker.domain.model.EnforcementDecision

class AppBlockerAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        val container = ServiceLocator.get(this)
        container.devicePolicyController.syncEnforcement(
            mode = container.appModeRepository.getCurrentMode(),
            blockedApps = container.blockListRepository.getBlockedAppsSnapshot(),
        )
        ProtectionKeepAliveService.start(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val packageName = event.packageName?.toString().orEmpty()
        if (packageName.isEmpty() || packageName == applicationContext.packageName) return

        val container = ServiceLocator.get(this)
        val windowTexts = collectWindowTexts(event)
        val decision = container.blockEvaluationEngine.evaluate(
            mode = container.appModeRepository.getCurrentMode(),
            blockedApps = container.blockListRepository.getBlockedAppsSnapshot(),
            foregroundPackage = packageName,
            windowTexts = windowTexts,
        )

        when (decision) {
            is EnforcementDecision.Allow -> Unit
            is EnforcementDecision.BlockAppLaunch -> {
                performGlobalAction(GLOBAL_ACTION_HOME)
                container.blockingNavigator.showBlockScreen(
                    title = "App Blocked",
                    message = "${decision.appDisplayName} is permanently on your block list and cannot be opened.",
                    targetName = decision.appDisplayName,
                )
            }
            is EnforcementDecision.BlockAppInstallation -> {
                performGlobalAction(GLOBAL_ACTION_HOME)
                container.blockingNavigator.showBlockScreen(
                    title = "Installation Blocked",
                    message = "Installing ${decision.appDisplayName} is permanently blocked by App Blocker.",
                    targetName = decision.appDisplayName,
                )
            }
            is EnforcementDecision.BlockTampering -> {
                performGlobalAction(GLOBAL_ACTION_HOME)
                container.blockingNavigator.showBlockScreen(
                    title = "Action Blocked — Armed Mode",
                    message = decision.reason,
                    targetName = "App Blocker",
                )
            }
        }
    }

    override fun onInterrupt() {
        // No ongoing speech or feedback to interrupt.
    }

    private fun collectWindowTexts(event: AccessibilityEvent): List<String> {
        val texts = ArrayList<String>(32)
        event.text?.forEach { charSeq ->
            val value = charSeq?.toString()?.trim()
            if (!value.isNullOrEmpty()) {
                texts.add(value)
            }
        }

        val root = rootInActiveWindow ?: return texts
        val remainingBudget = intArrayOf(MAX_NODES_TO_VISIT)
        collectNodeTexts(node = root, depth = 0, remainingBudget = remainingBudget, out = texts)
        return texts
    }

    private fun collectNodeTexts(
        node: AccessibilityNodeInfo?,
        depth: Int,
        remainingBudget: IntArray,
        out: MutableList<String>,
    ) {
        if (node == null || depth > MAX_TREE_DEPTH || remainingBudget[0] <= 0) return
        remainingBudget[0]--

        node.text?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let(out::add)
        node.contentDescription?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let(out::add)

        val childCount = node.childCount
        for (index in 0 until childCount) {
            if (remainingBudget[0] <= 0) break
            val child = node.getChild(index)
            collectNodeTexts(child, depth + 1, remainingBudget, out)
        }
    }

    companion object {
        private const val MAX_NODES_TO_VISIT = 80
        private const val MAX_TREE_DEPTH = 8
    }
}
