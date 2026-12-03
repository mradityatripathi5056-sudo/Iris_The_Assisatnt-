package com.softcode.irisadam

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import java.util.concurrent.ConcurrentLinkedDeque

/** Keeps the latest notifications so Iris/Adam can read them out. */
class NotifListener : NotificationListenerService() {

    data class Item(val pkg: String, val app: String, val title: String, val text: String, val time: Long)

    companion object {
        val recent = ConcurrentLinkedDeque<Item>()

        @Volatile
        var connected = false
    }

    override fun onListenerConnected() {
        connected = true
    }

    override fun onListenerDisconnected() {
        connected = false
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName == packageName) return
        val n = sbn.notification ?: return
        if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return
        val ex = n.extras ?: return
        val title = ex.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = (ex.getCharSequence(Notification.EXTRA_BIG_TEXT) ?: ex.getCharSequence(Notification.EXTRA_TEXT))
            ?.toString().orEmpty()
        if (title.isBlank() && text.isBlank()) return
        val app = try {
            packageManager.getApplicationLabel(packageManager.getApplicationInfo(sbn.packageName, 0)).toString()
        } catch (e: Exception) {
            sbn.packageName
        }
        recent.addFirst(Item(sbn.packageName, app, title, text.take(300), sbn.postTime))
        while (recent.size > 60) recent.pollLast()
    }
}
