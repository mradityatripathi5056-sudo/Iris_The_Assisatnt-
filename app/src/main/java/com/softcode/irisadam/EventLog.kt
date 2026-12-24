package com.softcode.irisadam

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.CopyOnWriteArrayList

/** Small in-memory log the setup screen shows: what was heard, said and done. */
object EventLog {
    private val lines = ArrayDeque<String>()
    private val listeners = CopyOnWriteArrayList<(String) -> Unit>()
    private val statusListeners = CopyOnWriteArrayList<(String) -> Unit>()
    private val fmt = SimpleDateFormat("HH:mm:ss", Locale.US)

    @Volatile
    var status: String = "Off"
        private set

    fun add(s: String) {
        val line = fmt.format(Date()) + "  " + s
        synchronized(lines) {
            lines.addLast(line)
            while (lines.size > 200) lines.removeFirst()
        }
        // one bad listener must not break logging (or the caller) for the rest
        listeners.forEach { try { it(line) } catch (_: Exception) { } }
    }

    fun all(): List<String> = synchronized(lines) { lines.toList() }

    fun setStatus(s: String) {
        status = s
        statusListeners.forEach { try { it(s) } catch (_: Exception) { } }
    }

    // chat bubbles for the app screen: role is "me", "iris", "adam" or "sys"
    data class Line(val role: String, val text: String, val time: Long = System.currentTimeMillis())
    private val chat = ArrayDeque<Line>()
    private val chatListeners = CopyOnWriteArrayList<(Line) -> Unit>()

    @Volatile private var file: File? = null
    private val saver = java.util.concurrent.Executors.newSingleThreadExecutor()

    /** Loads the saved chat history once (called by the app and the service). */
    fun init(ctx: Context) {
        if (file != null) return
        val f = File(ctx.filesDir, "chat_history.json")
        file = f
        try {
            if (f.exists()) {
                val a = JSONArray(f.readText())
                synchronized(chat) {
                    chat.clear()
                    for (i in 0 until a.length()) {
                        val o = a.optJSONObject(i) ?: continue
                        chat.addLast(Line(o.optString("r"), o.optString("t"), o.optLong("w")))
                    }
                }
            }
        } catch (_: Exception) {
        }
    }

    private fun persist() {
        val f = file ?: return
        val copy = synchronized(chat) { chat.toList() }
        saver.execute {
            try {
                val a = JSONArray()
                copy.forEach { a.put(JSONObject().put("r", it.role).put("t", it.text).put("w", it.time)) }
                f.writeText(a.toString())
            } catch (_: Exception) {
            }
        }
    }

    fun say(role: String, text: String) {
        val t = text.trim()
        if (t.isEmpty()) return
        val line = Line(role, t, System.currentTimeMillis())
        synchronized(chat) {
            chat.addLast(line)
            while (chat.size > 300) chat.removeFirst()
        }
        persist()
        chatListeners.forEach { try { it(line) } catch (_: Exception) { } }
    }

    fun clearChat() {
        synchronized(chat) { chat.clear() }
        persist()
    }

    /** Recent conversation for the assistant's memory, oldest first. */
    fun historyText(maxChars: Int): String {
        val lines = synchronized(chat) { chat.toList() }.filter { it.role != "sys" }
        val fmt = SimpleDateFormat("d MMM h:mm a", Locale.ENGLISH)
        val out = ArrayList<String>()
        var size = 0
        for (l in lines.reversed()) {
            val who = when (l.role) {
                "me" -> "User"
                "adam" -> "Adam"
                else -> "Nova"
            }
            val s = "[" + fmt.format(Date(l.time)) + "] " + who + ": " + l.text.replace('\n', ' ').take(220)
            if (size + s.length > maxChars) break
            out.add(s)
            size += s.length + 1
        }
        return out.reversed().joinToString("\n")
    }

    fun chatLines(): List<Line> = synchronized(chat) { chat.toList() }
    fun listenChat(l: (Line) -> Unit) = chatListeners.add(l)
    fun unlistenChat(l: (Line) -> Unit) = chatListeners.remove(l)

    fun listen(l: (String) -> Unit) = listeners.add(l)
    fun unlisten(l: (String) -> Unit) = listeners.remove(l)
    fun listenStatus(l: (String) -> Unit) = statusListeners.add(l)
    fun unlistenStatus(l: (String) -> Unit) = statusListeners.remove(l)
}
