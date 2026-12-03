package com.softcode.irisadam

import android.annotation.SuppressLint
import android.app.Notification
import android.content.Context
import android.telecom.TelecomManager

/** The call that is ringing right now (phone or WhatsApp), with its Answer / Decline buttons. */
object CallHub {
    data class CallInfo(
        val key: String,
        val name: String,
        val app: String,
        val answer: Notification.Action?,
        val decline: Notification.Action?
    )

    @Volatile
    var ringing: CallInfo? = null

    private val ANSWER = listOf("answer", "accept", "receive", "pick up", "उठाएं", "उत्तर", "जवाब", "स्वीकार")
    private val DECLINE = listOf("decline", "reject", "dismiss", "अस्वीकार", "काटें", "मना")

    private fun match(a: Notification.Action, words: List<String>): Boolean {
        val t = a.title?.toString()?.lowercase() ?: return false
        return words.any { t.contains(it) }
    }

    /** Returns the call if this notification is a ringing call. */
    fun fromNotification(key: String, pkg: String, n: Notification, appLabel: String): CallInfo? {
        if (n.category != Notification.CATEGORY_CALL) return null
        val actions = n.actions ?: return null
        val answer = actions.firstOrNull { match(it, ANSWER) } ?: return null
        val decline = actions.firstOrNull { match(it, DECLINE) }
        val title = n.extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val app = if (pkg in WhatsHub.PKGS) "WhatsApp" else if (appLabel.isBlank()) "phone" else appLabel
        return CallInfo(key, title.ifBlank { "Koi" }, app, answer, decline)
    }

    @SuppressLint("MissingPermission")
    @Suppress("DEPRECATION")
    fun answer(ctx: Context): Boolean {
        val action = ringing?.answer
        try {
            if (action != null) {
                action.actionIntent.send()
                return true
            }
            ctx.getSystemService(TelecomManager::class.java).acceptRingingCall()
            return true
        } catch (e: Exception) {
            EventLog.add("Call uthana nahi hua: ${e.message}")
            return false
        }
    }

    @SuppressLint("MissingPermission")
    @Suppress("DEPRECATION")
    fun decline(ctx: Context): Boolean {
        val action = ringing?.decline
        try {
            if (action != null) {
                action.actionIntent.send()
                return true
            }
            return ctx.getSystemService(TelecomManager::class.java).endCall()
        } catch (e: Exception) {
            EventLog.add("Call kaatna nahi hua: ${e.message}")
            return false
        }
    }
}
