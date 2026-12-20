package org.zw.helper.util

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.view.accessibility.AccessibilityEvent

class BotAccessibilityService : AccessibilityService() {
    companion object {
        @Volatile var instance: BotAccessibilityService? = null
        @Volatile var currentPkg: String = ""
    }

    override fun onServiceConnected() { instance = this }

    override fun onAccessibilityEvent(e: AccessibilityEvent?) {
        if (e?.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            currentPkg = e.packageName?.toString() ?: ""
        }
    }

    override fun onInterrupt() {}

    fun dispatch(g: GestureDescription): Boolean = dispatchGesture(g, null, null)
}
