package com.elitegents.app.service

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.elitegents.app.core.model.CapturedNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class ElitegentsNotificationListener : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        _instance.value = this
        refreshActive()
    }

    override fun onListenerDisconnected() {
        if (_instance.value === this) {
            _instance.value = null
        }
        super.onListenerDisconnected()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        sbn ?: return
        refreshActive()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        refreshActive()
    }

    fun refreshActive(): List<CapturedNotification> {
        val current = runCatching { activeNotifications }.getOrNull().orEmpty()
        val mapped = current
            .filter { it.packageName != packageName }
            .sortedByDescending { it.postTime }
            .take(50)
            .map { sbn ->
                val extras = sbn.notification.extras
                val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
                val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()
                val appName = runCatching {
                    val info = packageManager.getApplicationInfo(sbn.packageName, 0)
                    packageManager.getApplicationLabel(info).toString()
                }.getOrDefault(sbn.packageName)
                CapturedNotification(
                    key = sbn.key,
                    packageName = sbn.packageName,
                    appName = appName,
                    title = title,
                    text = text,
                    postTime = sbn.postTime
                )
            }
        _notifications.value = mapped
        return mapped
    }

    fun dismissAllClearable(): Boolean {
        return runCatching {
            cancelAllNotifications()
            refreshActive()
            true
        }.getOrDefault(false)
    }

    fun dismissByKey(key: String): Boolean {
        return runCatching {
            cancelNotification(key)
            refreshActive()
            true
        }.getOrDefault(false)
    }

    companion object {
        private val _instance = MutableStateFlow<ElitegentsNotificationListener?>(null)
        val instance: StateFlow<ElitegentsNotificationListener?> = _instance.asStateFlow()

        private val _notifications = MutableStateFlow<List<CapturedNotification>>(emptyList())
        val notifications: StateFlow<List<CapturedNotification>> = _notifications.asStateFlow()
    }
}
