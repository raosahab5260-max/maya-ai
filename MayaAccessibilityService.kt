package com.maya.assistant

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

class MayaAccessibilityService : AccessibilityService() {

    companion object {
        var instance: MayaAccessibilityService? = null
        var isPausedForPayment: Boolean = false
        var lastScreenText: String = ""
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (isPausedForPayment) return
        val pkg = event?.packageName?.toString() ?: ""
        // Auto-pause on common Indian payment apps for security
        if (pkg.contains("paytm") || pkg.contains("phonepe") || pkg.contains("paisa")) {
            return
        }
        val root = rootInActiveWindow ?: return
        val sb = StringBuilder()
        collectText(root, sb)
        lastScreenText = sb.toString().take(1500)
    }

    private fun collectText(node: AccessibilityNodeInfo?, sb: StringBuilder) {
        if (node == null) return
        node.text?.let { if (it.isNotBlank()) sb.append(it).append(" | ") }
        for (i in 0 until node.childCount) {
            collectText(node.getChild(i), sb)
        }
    }

    fun tapAt(x: Float, y: Float) {
        if (isPausedForPayment) return
        val path = Path().apply { moveTo(x, y) }
        val gesture = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, 80))
            .build()
        dispatchGesture(gesture, null, null)
    }

    override fun onInterrupt() {
        instance = null
    }

    override fun onDestroy() {
        super.onDestroy()
        instance = null
    }
}
