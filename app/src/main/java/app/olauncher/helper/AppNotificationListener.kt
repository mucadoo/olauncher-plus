package app.olauncher.helper

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import java.util.Collections

class AppNotificationListener : NotificationListenerService() {

    companion object {
        private val activePackages: MutableSet<String> =
            Collections.synchronizedSet(mutableSetOf())

        fun hasNotification(packageName: String): Boolean =
            packageName.isNotEmpty() && activePackages.contains(packageName)
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        refreshActive()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        super.onNotificationPosted(sbn)
        if (sbn != null && !sbn.isOngoing) {
            activePackages.add(sbn.packageName)
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        super.onNotificationRemoved(sbn)
        refreshActive()
    }

    private fun refreshActive() {
        try {
            val current = activeNotifications
                ?.filter { !it.isOngoing }
                ?.map { it.packageName }
                ?.toSet()
                ?: emptySet()
            synchronized(activePackages) {
                activePackages.clear()
                activePackages.addAll(current)
            }
        } catch (_: Exception) {
        }
    }
}
