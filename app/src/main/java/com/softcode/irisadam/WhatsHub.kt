package com.softcode.irisadam

import android.app.Notification
import android.app.Person
import android.app.RemoteInput
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Parcelable

/**
 * WhatsApp chats seen through notifications: recent messages per chat, and the
 * notification's own Reply button so Iris can answer without opening WhatsApp.
 */
object WhatsHub {
    data class Msg(val sender: String?, val text: String, val time: Long)

    class Convo(val name: String, val pkg: String) {
        var group = false
        val msgs = ArrayDeque<Msg>()
        var reply: Notification.Action? = null
        var lastTime = 0L
        var unread = 0
        var lastAuto = 0L
    }

    private val convos = LinkedHashMap<String, Convo>()
    val PKGS = setOf("com.whatsapp", "com.whatsapp.w4b")

    private val countSuffix = Regex("""\s*\(\d+\s+\S+\)\s*$""")

    @Suppress("DEPRECATION")
    private fun messageBundles(ex: Bundle): Array<Parcelable>? =
        if (Build.VERSION.SDK_INT >= 33) ex.getParcelableArray(Notification.EXTRA_MESSAGES, Parcelable::class.java)
        else ex.getParcelableArray(Notification.EXTRA_MESSAGES)

    @Suppress("DEPRECATION")
    private fun person(b: Bundle): Person? =
        if (Build.VERSION.SDK_INT >= 33) b.getParcelable("sender_person", Person::class.java)
        else b.getParcelable("sender_person")

    /** Returns the chat and its new incoming messages, or null if nothing new. */
    @Synchronized
    fun onNotification(pkg: String, n: Notification): Pair<Convo, List<Msg>>? {
        if (n.flags and Notification.FLAG_GROUP_SUMMARY != 0) return null
        val ex = n.extras ?: return null
        val title = ex.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val convTitle = ex.getCharSequence(Notification.EXTRA_CONVERSATION_TITLE)?.toString()
        var name = (convTitle ?: title).replace(countSuffix, "").trim()
        if (name.isEmpty() || name.equals("WhatsApp", true)) return null
        val isGroup = (Build.VERSION.SDK_INT >= 28 && ex.getBoolean(Notification.EXTRA_IS_GROUP_CONVERSATION)) || convTitle != null
        if (name.length > 60) name = name.take(60)

        val parsed = ArrayList<Msg>()
        messageBundles(ex)?.forEach { p ->
            val b = p as? Bundle ?: return@forEach
            val text = b.getCharSequence("text")?.toString() ?: return@forEach
            val time = b.getLong("time")
            val sender = b.getCharSequence("sender")?.toString() ?: person(b)?.name?.toString()
            parsed.add(Msg(sender, text, time))
        }
        if (parsed.isEmpty()) {
            val text = (ex.getCharSequence(Notification.EXTRA_BIG_TEXT) ?: ex.getCharSequence(Notification.EXTRA_TEXT))
                ?.toString() ?: return null
            if (text.isBlank()) return null
            parsed.add(Msg(title, text, n.`when`))
        }

        val c = convos.getOrPut(name) { Convo(name, pkg) }
        convos.remove(name)
        convos[name] = c
        while (convos.size > 40) convos.remove(convos.keys.first())
        c.group = isGroup
        n.actions?.firstOrNull { it.remoteInputs?.isNotEmpty() == true }?.let { c.reply = it }

        val fresh = parsed.filter { it.time > c.lastTime && it.sender != null }
        for (m in parsed.filter { it.time > c.lastTime }) {
            c.msgs.addLast(m)
            while (c.msgs.size > 25) c.msgs.removeFirst()
        }
        c.lastTime = maxOf(c.lastTime, parsed.maxOf { it.time })
        if (fresh.isEmpty()) return null
        c.unread += fresh.size
        return c to fresh
    }

    @Synchronized
    fun find(name: String): Convo? {
        val q = name.trim().lowercase()
        if (q.isEmpty()) return null
        return convos.values.lastOrNull { it.name.lowercase() == q }
            ?: convos.values.lastOrNull { it.name.lowercase().contains(q) }
            ?: convos.values.lastOrNull { q.contains(it.name.lowercase()) && it.name.length >= 3 }
    }

    @Synchronized
    fun all(): List<Convo> = convos.values.toList().reversed()

    @Synchronized
    fun markRead(c: Convo) {
        c.unread = 0
    }

    /** Sends a reply through the notification's Reply button. */
    fun reply(ctx: Context, c: Convo, text: String): Boolean {
        val a = c.reply ?: return false
        val inputs = a.remoteInputs ?: return false
        if (inputs.isEmpty()) return false
        return try {
            val intent = Intent()
            val b = Bundle()
            for (ri in inputs) b.putCharSequence(ri.resultKey, text)
            RemoteInput.addResultsToIntent(inputs, intent, b)
            a.actionIntent.send(ctx, 0, intent)
            synchronized(this) {
                c.msgs.addLast(Msg(null, text, System.currentTimeMillis()))
                c.unread = 0
            }
            true
        } catch (e: Exception) {
            EventLog.add("WhatsApp reply nahi gaya: ${e.message}")
            false
        }
    }
}
