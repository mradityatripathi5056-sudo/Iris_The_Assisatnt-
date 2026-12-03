package com.softcode.irisadam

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
    var status: String = "Band hai"
        private set

    fun add(s: String) {
        val line = fmt.format(Date()) + "  " + s
        synchronized(lines) {
            lines.addLast(line)
            while (lines.size > 200) lines.removeFirst()
        }
        listeners.forEach { it(line) }
    }

    fun all(): List<String> = synchronized(lines) { lines.toList() }

    fun setStatus(s: String) {
        status = s
        statusListeners.forEach { it(s) }
    }

    fun listen(l: (String) -> Unit) = listeners.add(l)
    fun unlisten(l: (String) -> Unit) = listeners.remove(l)
    fun listenStatus(l: (String) -> Unit) = statusListeners.add(l)
    fun unlistenStatus(l: (String) -> Unit) = statusListeners.remove(l)
}
