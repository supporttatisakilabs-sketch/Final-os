package com.example.system

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Minimal, privacy-preserving AccessibilityService used exclusively to trigger
 * Android's system Notification Shade and Quick Settings via virtual mouse top-edge
 * drag or Action Center controls. canRetrieveWindowContent is explicitly false.
 */
class DeskDroidAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        _isServiceConnected.value = true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Intentionally no-op: no window content inspection or tracking.
    }

    override fun onInterrupt() {
        // Intentionally no-op.
    }

    override fun onUnbind(intent: Intent?): Boolean {
        if (instance === this) {
            instance = null
        }
        _isServiceConnected.value = false
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        if (instance === this) {
            instance = null
        }
        _isServiceConnected.value = false
        super.onDestroy()
    }

    companion object {
        @Volatile
        private var instance: DeskDroidAccessibilityService? = null

        private val _isServiceConnected = MutableStateFlow(false)
        val isServiceConnected: StateFlow<Boolean> = _isServiceConnected.asStateFlow()

        fun openNotificationShade(): Boolean {
            return runCatching {
                instance?.performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS) == true
            }.getOrDefault(false)
        }

        fun openQuickSettings(): Boolean {
            return runCatching {
                instance?.performGlobalAction(GLOBAL_ACTION_QUICK_SETTINGS) == true
            }.getOrDefault(false)
        }
    }
}
