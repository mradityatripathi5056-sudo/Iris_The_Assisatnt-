package com.softcode.irisadam

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import java.util.concurrent.ConcurrentLinkedDeque

/** Reads notifications: keeps recent ones, tracks WhatsApp chats and ringing calls, and can switch DND. */
class NotifListener : NotificationListenerService() {

    data class Item(val pkg: String, val app: String, val title: String, val text: String, val time: Long)

    companion object {
        val recent = ConcurrentLinkedDeque<Item>()

        @Volatile
        var connected = false

        @Volatile
        var instance: NotifListener? = null
    }

    override fun onListenerConnected() {
        connected = true
        instance = this
    }

    override fun onListenerDisconnected() {
        connected = false
        instance = null
    }

    fun setDnd(on: Boolean) {
        requestInterruptionFilter(if (on) INTERRUPTION_FILTER_PRIORITY else INTERRUPTION_FILTER_ALL)
    }

    private fun label(pkg: String): String = try {
        packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
    } catch (e: Exception) {
        pkg
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName == packageName) return
        val n = sbn.notification ?: return
        try {
            // ringing call
            if (n.category == Notification.CATEGORY_CALL) {
                val call = CallHub.fromNotification(sbn.key, sbn.packageName, n, label(sbn.packageName))
                if (call != null && CallHub.ringing?.key != call.key) {
                    CallHub.ringing = call
                    AssistantService.instance?.onIncomingCall(call)
                }
                return
            }
            // whatsapp message
            if (sbn.packageName in WhatsHub.PKGS) {
                val r = WhatsHub.onNotification(sbn.packageName, n)
                if (r != null) AssistantService.instance?.onWhatsApp(r.first, r.second) ?: AutoReply.check(this, r.first)
            }
        } catch (e: Exception) {
            EventLog.add("Notification padhne mein dikkat: ${e.message}")
        }
        if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return
        val ex = n.extras ?: return
        val title = ex.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = (ex.getCharSequence(Notification.EXTRA_BIG_TEXT) ?: ex.getCharSequence(Notification.EXTRA_TEXT))
            ?.toString().orEmpty()
        if (title.isBlank() && text.isBlank()) return
        recent.addFirst(Item(sbn.packageName, label(sbn.packageName), title, text.take(300), sbn.postTime))
        while (recent.size > 60) recent.pollLast()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        if (CallHub.ringing?.key == sbn.key) {
            CallHub.ringing = null
            AssistantService.instance?.onCallGone()
        }
    }
}
