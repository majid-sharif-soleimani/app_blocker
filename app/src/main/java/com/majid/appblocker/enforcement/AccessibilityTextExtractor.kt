package com.majid.appblocker.enforcement

import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/**
 * Single-responsibility helper that extracts visible text from an accessibility event
 * and active window hierarchy with strict depth and node-count bounds.
 */
object AccessibilityTextExtractor {

    private const val MAX_NODES_TO_VISIT = 150
    private const val MAX_TREE_DEPTH = 12

    fun extract(event: AccessibilityEvent, rootNode: AccessibilityNodeInfo?): List<String> {
        val texts = ArrayList<String>(32)
        event.text?.forEach { charSeq ->
            charSeq?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let(texts::add)
        }

        if (rootNode == null) return texts
        val remainingBudget = intArrayOf(MAX_NODES_TO_VISIT)
        collectNodeTexts(node = rootNode, depth = 0, remainingBudget = remainingBudget, out = texts)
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
            collectNodeTexts(node.getChild(index), depth + 1, remainingBudget, out)
        }
    }
}
