package com.softcode.irisadam

import android.content.Context

/** Know-how for common apps (where the buttons are, direct links), read from assets/app_guide.md. */
object AppGuide {

    class G(val name: String, val keys: List<String>, val pkgs: List<String>, val text: String)

    @Volatile
    private var all: List<G>? = null

    fun list(ctx: Context): List<G> {
        all?.let { return it }
        val out = ArrayList<G>()
        try {
            val raw = ctx.assets.open("app_guide.md").bufferedReader().use { it.readText() }
            var head: String? = null
            val body = StringBuilder()
            fun flush() {
                val h = head ?: return
                val parts = h.split("|").map { it.trim() }
                val name = parts.getOrElse(0) { "" }
                val keys = (listOf(name) + parts.getOrElse(1) { "" }.split(",")).map { norm(it) }.filter { it.isNotEmpty() }
                val pkgs = parts.getOrElse(2) { "" }.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                out.add(G(name, keys.distinct(), pkgs, body.toString().trim()))
            }
            for (line in raw.lines()) {
                if (line.startsWith("## ")) {
                    flush()
                    head = line.removePrefix("## ")
                    body.setLength(0)
                } else if (head != null && !line.startsWith("# ")) {
                    body.append(line).append('\n')
                }
            }
            flush()
        } catch (e: Exception) {
            EventLog.add("App guide load nahi hua: ${e.message}")
        }
        all = out
        return out
    }

    fun norm(s: String): String = s.lowercase().filter { it.isLetterOrDigit() }

    fun general(ctx: Context): String = list(ctx).firstOrNull { it.name == "General" }?.text ?: ""

    /** Guides that match an app name, best first. */
    fun matches(ctx: Context, query: String): List<G> {
        val q = norm(query)
        if (q.isEmpty()) return emptyList()
        val raw = query.trim().lowercase()
        val scored = ArrayList<Pair<G, Int>>()
        for (g in list(ctx)) {
            if (g.name == "General") continue
            val sc = when {
                g.pkgs.any { it.lowercase() == raw } -> 100
                g.keys.any { it == q } -> 95
                q.length >= 4 && g.keys.any { it.startsWith(q) } -> 70
                g.keys.any { it.length >= 4 && q.startsWith(it) } -> 60
                q.length >= 5 && g.keys.any { it.contains(q) } -> 50
                else -> 0
            }
            if (sc > 0) scored.add(g to sc)
        }
        return scored.sortedByDescending { it.second }.map { it.first }
    }

    fun forPackage(ctx: Context, pkg: String): G? = list(ctx).firstOrNull { g -> g.pkgs.any { it == pkg } }

    fun count(ctx: Context): Int = list(ctx).count { it.name != "General" && it.name != "Blocked apps" }
}
