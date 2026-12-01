package com.example.system

import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class LivePhoneNotification(
    val key: String,
    val packageName: String,
    val appName: String,
    val title: String,
    val text: String,
    val postTime: Long,
    val isOngoing: Boolean,
    val contentIntent: PendingIntent? = null
)

object LiveNotificationBridge {
    private val _liveNotifications = MutableStateFlow<List<LivePhoneNotification>>(emptyList())
    val liveNotifications: StateFlow<List<LivePhoneNotification>> = _liveNotifications.asStateFlow()

    private val _isListenerConnected = MutableStateFlow(false)
    val isListenerConnected: StateFlow<Boolean> = _isListenerConnected.asStateFlow()

    @Volatile
    private var serviceRef: DeskDroidNotificationListenerService? = null

    internal fun attachService(service: DeskDroidNotificationListenerService) {
        serviceRef = service
        _isListenerConnected.value = true
    }

    internal fun detachService(service: DeskDroidNotificationListenerService) {
        if (serviceRef === service) {
            serviceRef = null
        }
        _isListenerConnected.value = false
    }

    internal fun updateNotifications(items: List<LivePhoneNotification>) {
        _liveNotifications.value = items
    }

    fun isEnabled(context: Context): Boolean {
        if (_isListenerConnected.value) return true
        val flat = runCatching {
            Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
        }.getOrNull().orEmpty()
        return flat.contains(context.packageName)
    }

    fun launchNotification(context: Context, key: String): Boolean {
        val target = _liveNotifications.value.firstOrNull { it.key == key } ?: return false
        val pi = target.contentIntent
        if (pi != null) {
            val sent = runCatching {
                pi.send()
                true
            }.getOrDefault(false)
            if (sent) return true
        }
        val launchIntent = context.packageManager.getLaunchIntentForPackage(target.packageName)
            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return if (launchIntent != null) {
            runCatching {
                context.startActivity(launchIntent)
                true
            }.getOrDefault(false)
        } else {
            false
        }
    }

    fun dismissNotification(key: String) {
        val svc = serviceRef
        if (svc != null) {
            runCatching { svc.cancelNotification(key) }
        }
        _liveNotifications.value = _liveNotifications.value.filterNot { it.key == key && !it.isOngoing }
    }

    fun clearAllDismissible() {
        val svc = serviceRef
        val dismissible = _liveNotifications.value.filter { !it.isOngoing }
        if (svc != null) {
            dismissible.forEach { n ->
                runCatching { svc.cancelNotification(n.key) }
            }
        }
        _liveNotifications.value = _liveNotifications.value.filter { it.isOngoing }
    }
}

class DeskDroidNotificationListenerService : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        LiveNotificationBridge.attachService(this)
        syncActiveNotifications()
    }

    override fun onListenerDisconnected() {
        LiveNotificationBridge.detachService(this)
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        syncActiveNotifications()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        super.onNotificationRemoved(sbn)
        syncActiveNotifications()
    }

    override fun onDestroy() {
        LiveNotificationBridge.detachService(this)
        super.onDestroy()
    }

    private fun syncActiveNotifications() {
        val raw = runCatching { activeNotifications }.getOrNull() ?: return
        val pm = applicationContext.packageManager
        val mapped = raw.mapNotNull { sbn ->
            if (sbn.packageName == packageName) return@mapNotNull null
            val notif = sbn.notification ?: return@mapNotNull null
            if ((notif.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return@mapNotNull null

            val extras = notif.extras
            val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
            val text = (extras?.getCharSequence(Notification.EXTRA_BIG_TEXT)
                ?: extras?.getCharSequence(Notification.EXTRA_TEXT))?.toString()?.trim().orEmpty()
            if (title.isBlank() && text.isBlank()) return@mapNotNull null

            val appName = runCatching {
                val ai = pm.getApplicationInfo(sbn.packageName, 0)
                pm.getApplicationLabel(ai).toString()
            }.getOrDefault(sbn.packageName.substringAfterLast('.'))

            LivePhoneNotification(
                key = sbn.key,
                packageName = sbn.packageName,
                appName = appName,
                title = title.ifBlank { appName },
                text = text.ifBlank { "New notification" },
                postTime = sbn.postTime,
                isOngoing = sbn.isOngoing,
                contentIntent = notif.contentIntent
            )
        }.sortedByDescending { it.postTime }

        LiveNotificationBridge.updateNotifications(mapped)
    }
}
