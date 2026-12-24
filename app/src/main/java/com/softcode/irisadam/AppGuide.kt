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
        // Only cache a successful parse; a failure must not poison the cache forever.
        if (out.isNotEmpty()) all = out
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

    private val categories: List<Pair<String, Set<String>>> = listOf(
        "Chat & Social" to setOf("WhatsApp", "Telegram", "Instagram", "Facebook", "Messenger", "Snapchat", "X (Twitter)", "LinkedIn", "Threads", "Pinterest", "Reddit", "Quora", "Discord", "Signal", "ShareChat", "Moj", "Josh", "Truecaller"),
        "Video & Music" to setOf("YouTube", "YouTube Music", "Spotify", "JioSaavn", "Gaana", "Wynk Music", "Amazon Music", "Apple Music", "Netflix", "Prime Video", "JioHotstar", "SonyLIV", "ZEE5", "MX Player", "VLC", "JioTV", "Pocket FM", "Kuku FM", "Shazam"),
        "Google & Work" to setOf("Gmail", "Outlook", "Google Meet", "Zoom", "Microsoft Teams", "Chrome", "Firefox", "Samsung Internet", "Brave", "Google", "Gemini", "ChatGPT", "Claude", "Perplexity", "Google Maps", "Google Photos", "Gallery", "Camera", "Google Drive", "Google Docs", "Google Sheets", "Google Slides", "Calendar", "Google Keep", "Google Lens", "Google Translate", "Microsoft 365", "WPS Office", "CamScanner", "Adobe Scan", "Canva", "Snapseed", "PicsArt", "InShot", "VN Editor", "Samsung Notes", "Google Classroom", "Google News"),
        "Shopping & Food" to setOf("Amazon", "Flipkart", "Meesho", "Myntra", "Ajio", "Nykaa", "Shopsy", "Snapdeal", "Lenskart", "JioMart", "Blinkit", "Zepto", "Swiggy", "Zomato", "BigBasket", "Tata 1mg", "PharmEasy", "Urban Company", "OLX", "Practo"),
        "Travel & Rides" to setOf("Uber", "Ola", "Rapido", "Namma Yatri", "IRCTC Rail Connect", "Where is my Train", "ixigo", "MakeMyTrip", "Goibibo", "RedBus", "Cleartrip", "IndiGo", "Booking.com", "Airbnb", "OYO"),
        "Phone & System" to setOf("Phone", "Messages", "Contacts", "Play Store", "Files", "Clock", "Calculator", "Recorder", "Settings", "Google Home", "Google Fit", "Samsung Health", "DigiLocker", "mAadhaar", "UMANG", "MyJio", "Airtel Thanks", "Vi", "Alexa"),
        "Games" to setOf("Free Fire", "BGMI", "Ludo King", "Candy Crush", "Subway Surfers", "Clash of Clans", "Chess.com"),
        "Learning, News & Jobs" to setOf("Duolingo", "Physics Wallah", "Cricbuzz", "Dailyhunt", "Inshorts", "Apna", "Naukri")
    )

    /** Compact category -> app names from the playbook, for the list_apps tool. */
    fun listNames(ctx: Context, category: String): String {
        val guides = list(ctx).filter { it.name != "General" && it.name != "Blocked apps" }
        val grouped = LinkedHashMap<String, MutableList<String>>()
        for (g in guides) {
            val cat = categories.firstOrNull { g.name in it.second }?.first ?: "Other"
            grouped.getOrPut(cat) { ArrayList() }.add(g.name)
        }
        val q = category.trim().lowercase()
        val sb = StringBuilder()
        if (q.isEmpty()) {
            sb.append("Nova in apps ki playbook jaanti hai (app_guide se steps lo, open_app se kholo):\n")
            for ((cat, names) in grouped) sb.append(cat).append(": ").append(names.joinToString(", ")).append('\n')
        } else {
            val hitCats = grouped.filterKeys { it.lowercase().contains(q) || q.contains(it.lowercase().substringBefore(" &")) }
            if (hitCats.isNotEmpty()) {
                for ((cat, names) in hitCats) sb.append(cat).append(": ").append(names.joinToString(", ")).append('\n')
            } else {
                val nq = norm(q)
                val hits = guides.filter { g -> g.keys.any { it.contains(nq) } }.map { it.name }
                sb.append(if (hits.isEmpty()) "'$category' category/app playbook mein nahi mila. Bina category ke list_apps karo." else hits.joinToString(", ")).append('\n')
            }
        }
        sb.append("Bank/UPI/payment/trading apps (Paytm, PhonePe, GPay...): sirf khol sakti hoon, andar kuch nahi — user khud kare.")
        return sb.toString()
    }
}
