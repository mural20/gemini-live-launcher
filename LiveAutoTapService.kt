package com.helper.geminilive

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class LiveAutoTapService : AccessibilityService() {

    companion object {
        @Volatile
        private var armedUntilMs: Long = 0L

        fun armTrigger(durationMs: Long = 8000L) {
            armedUntilMs = System.currentTimeMillis() + durationMs
        }
    }

    private val handler = Handler(Looper.getMainLooper())
    private var fallbackScheduled = false

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (System.currentTimeMillis() > armedUntilMs) {
            fallbackScheduled = false
            return
        }

        val root = rootInActiveWindow ?: return

        // 1. Try finding the Gemini Live button via accessibility label or text
        val liveNode = findLiveButton(root)
        if (liveNode != null) {
            armedUntilMs = 0L
            fallbackScheduled = false
            clickNodeOrParent(liveNode)
            return
        }

        // 2. Fallback: tap bottom-right corner after 1.2s if node label differs on this device
        if (!fallbackScheduled) {
            fallbackScheduled = true
            handler.postDelayed({
                if (System.currentTimeMillis() <= armedUntilMs) {
                    armedUntilMs = 0L
                    performBottomRightTap()
                }
                fallbackScheduled = false
            }, 1200L)
        }
    }

    private fun findLiveButton(node: AccessibilityNodeInfo?): AccessibilityNodeInfo? {
        if (node == null) return null

        val desc = node.contentDescription?.toString()?.lowercase() ?: ""
        val text = node.text?.toString()?.lowercase() ?: ""
        val viewId = node.viewIdResourceName?.lowercase() ?: ""

        if (desc.contains("live") || text == "live" || viewId.contains("live")) {
            return node
        }

        for (i in 0 until node.childCount) {
            val found = findLiveButton(node.getChild(i))
            if (found != null) return found
        }
        return null
    }

    private fun clickNodeOrParent(node: AccessibilityNodeInfo) {
        var current: AccessibilityNodeInfo? = node
        while (current != null) {
            if (current.isClickable) {
                current.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                return
            }
            current = current.parent
        }
    }

    private fun performBottomRightTap() {
        val metrics = resources.displayMetrics
        val x = metrics.widthPixels * 0.88f
        val y = metrics.heightPixels * 0.91f

        val path = Path().apply { moveTo(x, y) }
        val stroke = GestureDescription.StrokeDescription(path, 0L, 60L)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        dispatchGesture(gesture, null, null)
    }

    override fun onInterrupt() {
        armedUntilMs = 0L
    }
}
