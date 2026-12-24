package com.softcode.irisadam

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Path
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.Display
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import java.io.ByteArrayOutputStream

/**
 * Accessibility service: lets Nova/Adam read the screen, tap, type, scroll and press system buttons.
 * Refuses to act inside banking, UPI, payment and trading apps.
 */
class PhoneControl : AccessibilityService() {

    companion object {
        @Volatile
        var instance: PhoneControl? = null

        /** Set by AssistantService from Prefs.fastMode: smaller screen dumps, faster settling. */
        @Volatile
        var fastMode: Boolean = true

        private val BLOCKED = listOf(
            "paytm", "phonepe", "com.google.android.apps.nbu.paisa", "bhim", "upi", "bank", "sbi",
            "hdfc", "icici", "axis", "kotak", "yono", "mobikwik", "dreamplug", "cred", "groww",
            "zerodha", "upstox", "angelbroking", "angelone", "dhan", "metatrader", "net.metaquotes",
            "amazon.pay", "freecharge", "bajajfinserv", "pnb", "canara", "bankofbaroda", "unionbank",
            "dream11", "mpl.androidapp", "rummy", "walletnfcrel"
        )
    }

    override fun onServiceConnected() {
        instance = this
        Diag.note("Accessibility on")
        EventLog.add("Phone control (Accessibility) on")
        AssistantService.instance?.phoneControlReady()
        if (AssistantService.instance == null && Prefs(this).wantOn) {
            Reminders.startPrompt(this, "Nova ruki hui hai. Yahan tap kariye, Nova phir se sunne lagegi.")
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

    override fun onInterrupt() {}

    override fun onUnbind(intent: Intent?): Boolean {
        instance = null
        Diag.note("Accessibility band hui (system ne unbind kiya)")
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        instance = null
        super.onDestroy()
    }

    fun currentPackage(): String = rootInActiveWindow?.packageName?.toString() ?: ""

    fun blocked(): Boolean {
        val p = currentPackage().lowercase()
        return BLOCKED.any { p.contains(it) }
    }

    private val blockedMsg = "Ye bank/payment/trading app hai. Isme main kuch nahi karti/karta, user khud kare."

    // ---------------------------------------------------------------- reading
    // The screen is turned into a short numbered list of things that can be tapped or typed into,
    // plus plain texts. Numbers are only trusted while the screen has not changed.

    class El(val node: AccessibilityNodeInfo, val kind: String, val label: String, val pos: String)

    @Volatile private var els: List<El> = emptyList()
    @Volatile private var sig = 0

    private fun screenSize(): Pair<Int, Int> {
        val wm = getSystemService(android.view.WindowManager::class.java)
        return if (Build.VERSION.SDK_INT >= 30) {
            val b = wm.maximumWindowMetrics.bounds
            b.width() to b.height()
        } else {
            val m = android.util.DisplayMetrics()
            @Suppress("DEPRECATION")
            wm.defaultDisplay.getRealMetrics(m)
            m.widthPixels to m.heightPixels
        }
    }

    private fun roots(): List<AccessibilityNodeInfo> {
        val out = ArrayList<AccessibilityNodeInfo>()
        try {
            val (sw, sh) = screenSize()
            val r = Rect()
            val list = windows.filter {
                when (it.type) {
                    android.view.accessibility.AccessibilityWindowInfo.TYPE_APPLICATION -> true
                    android.view.accessibility.AccessibilityWindowInfo.TYPE_SYSTEM -> {
                        it.getBoundsInScreen(r)
                        r.height() > sh * 0.3f && r.width() > sw * 0.5f
                    }
                    else -> false
                }
            }.sortedByDescending { it.layer }
            for (w in list.take(3)) w.root?.let { out.add(it) }
        } catch (_: Exception) {
        }
        if (out.isEmpty()) rootInActiveWindow?.let { out.add(it) }
        return out
    }

    private fun childTexts(n: AccessibilityNodeInfo, out: MutableList<String>, depth: Int) {
        if (depth > 6 || out.size >= 3) return
        for (i in 0 until n.childCount) {
            val c = n.getChild(i) ?: continue
            if (!c.isVisibleToUser) continue
            val t = c.text?.toString()?.trim().orEmpty().ifEmpty { c.contentDescription?.toString()?.trim().orEmpty() }
            if (t.isNotEmpty() && out.size < 3) out.add(t.replace('\n', ' ').take(40))
            childTexts(c, out, depth + 1)
        }
    }

    private fun pos(n: AccessibilityNodeInfo, sw: Int, sh: Int): String {
        val r = Rect()
        n.getBoundsInScreen(r)
        val v = when {
            r.centerY() < sh / 3 -> "top"
            r.centerY() > sh * 2 / 3 -> "bottom"
            else -> "middle"
        }
        val h = when {
            r.centerX() < sw / 3 -> "left"
            r.centerX() > sw * 2 / 3 -> "right"
            else -> "center"
        }
        return "$v-$h"
    }

    private fun collect(n: AccessibilityNodeInfo, out: MutableList<El>, inAction: Boolean, depth: Int, sw: Int, sh: Int) {
        if (depth > 50 || out.size >= if (fastMode) 50 else 120) return
        if (!n.isVisibleToUser) return
        val text = n.text?.toString()?.trim().orEmpty()
        val desc = n.contentDescription?.toString()?.trim().orEmpty()
        val action = n.isClickable || n.isLongClickable || n.isEditable || n.isCheckable
        if (action) {
            val kind = when {
                n.isPassword -> "Password"
                n.isEditable -> "Input"
                n.isCheckable -> if (n.isChecked) "Switch ON" else "Switch OFF"
                else -> "Button"
            }
            var label = when {
                n.isPassword -> "(chhupa hua, isme kuch mat bharo)"
                n.isEditable -> {
                    val hint = n.hintText?.toString().orEmpty()
                    (if (hint.isNotEmpty()) "$hint: " else "") + "'" + text + "'"
                }
                text.isNotEmpty() -> text
                desc.isNotEmpty() -> desc
                else -> {
                    val l = ArrayList<String>()
                    childTexts(n, l, 0)
                    l.joinToString(" · ").ifEmpty { n.viewIdResourceName?.substringAfter(":id/").orEmpty().ifEmpty { "(bina naam)" } }
                }
            }
            label = label.replace('\n', ' ')
            val cap = if (fastMode) 45 else 80
            if (label.length > cap) label = label.take(cap) + "..."
            out.add(El(n, kind, label, pos(n, sw, sh)))
        } else if (!inAction && (text.isNotEmpty() || desc.isNotEmpty())) {
            var label = text.ifEmpty { desc }.replace('\n', ' ')
            val cap = if (fastMode) 45 else 80
            if (label.length > cap) label = label.take(cap) + "..."
            out.add(El(n, "Text", label, pos(n, sw, sh)))
        }
        for (i in 0 until n.childCount) {
            val c = n.getChild(i) ?: continue
            collect(c, out, inAction || action, depth + 1, sw, sh)
        }
    }

    private fun snapshot(): List<El> {
        val (sw, sh) = screenSize()
        val out = ArrayList<El>()
        for (r in roots()) collect(r, out, false, 0, sw, sh)
        return out
    }

    private fun sigOf(l: List<El>): Int = l.joinToString("|") { it.kind + it.label }.hashCode()

    private fun format(l: List<El>): String {
        val sb = StringBuilder("App: ").append(currentPackage()).append('\n')
        val maxEls = if (fastMode) 50 else 120
        val maxChars = if (fastMode) 2200 else 4500
        for (i in l.indices) {
            if (i >= maxEls) {
                sb.append("... (aur bhi hai, scroll karke dekho)")
                break
            }
            val e = l[i]
            sb.append('[').append(i).append("] ").append(e.kind).append(" '").append(e.label).append("'")
            if (!fastMode) sb.append(" (").append(e.pos).append(")")
            sb.append('\n')
            if (sb.length > maxChars) {
                sb.append("... (aur bhi hai, scroll karke dekho)")
                break
            }
        }
        if (l.isEmpty()) sb.append("Screen par padhne layak kuch nahi mila. look_at_screen try karo.")
        return sb.toString()
    }

    fun readScreen(): String {
        if (blocked()) return blockedMsg
        val s = snapshot()
        els = s
        sig = sigOf(s)
        return format(s)
    }

    /** Waits for the screen to settle after an action, then returns it. */
    fun screenAfterAction(): String {
        SystemClock.sleep(if (fastMode) 90 else 200)
        var last = sigOf(snapshot())
        val end = SystemClock.elapsedRealtime() + if (fastMode) 800 else 1500
        while (SystemClock.elapsedRealtime() < end) {
            SystemClock.sleep(if (fastMode) 80 else 180)
            val now = sigOf(snapshot())
            if (now == last) break
            last = now
        }
        if (blocked()) return blockedMsg
        return "Nayi screen (read_screen dobara mat karo):\n" + readScreen()
    }

    fun waitForPackage(pkg: String, timeoutMs: Long): Boolean {
        val end = SystemClock.elapsedRealtime() + timeoutMs
        while (SystemClock.elapsedRealtime() < end) {
            if (currentPackage() == pkg) return true
            SystemClock.sleep(100)
        }
        return false
    }

    // ---------------------------------------------------------------- acting

    private fun stale(cur: List<El>): String {
        els = cur
        sig = sigOf(cur)
        return "Screen badal gayi thi, isliye tap NAHI kiya. Nayi screen:\n" + format(cur) + "\nAb sahi number chuno."
    }

    /** Picks an element by number (from the last screen) or by its text. Returns the element or a message. */
    private fun pick(target: String, cur: List<El>, onlyInputs: Boolean): Any {
        val t = target.trim()
        val idx = t.toIntOrNull()
        if (idx != null) {
            if (sigOf(cur) != sig || idx !in els.indices) return stale(cur)
            return els[idx]
        }
        val q = t.lowercase()
        val scored = ArrayList<Triple<Int, El, Int>>()
        cur.forEachIndexed { i, e ->
            if (onlyInputs && e.kind != "Input") return@forEachIndexed
            val l = e.label.lowercase().trim('\'')
            var sc = when {
                l == q -> 30
                l.startsWith(q) -> 20
                l.contains(q) -> 10
                else -> 0
            }
            if (sc > 0) {
                if (e.kind != "Text") sc += 5
                scored.add(Triple(i, e, sc))
            }
        }
        els = cur
        sig = sigOf(cur)
        if (scored.isEmpty()) return "'$t' screen par nahi mila. Screen:\n" + format(cur)
        val best = scored.maxOf { it.third }
        val top = scored.filter { it.third == best }
        if (top.size > 1) {
            return "'$t' ${top.size} jagah mila: " + top.take(6).joinToString("; ") { "[${it.first}] ${it.second.kind} '${it.second.label}' (${it.second.pos})" } +
                ". Sahi number ke saath dobara tap karo."
        }
        return top[0].second
    }

    fun tap(target: String): String {
        if (blocked()) return blockedMsg
        if (target.isBlank()) return "Kya tap karna hai?"
        val r = pick(target, snapshot(), false)
        if (r is String) return r
        val el = r as El
        if (!click(el.node)) return "Tap nahi hua."
        return "Tap kiya: '${el.label}'.\n" + screenAfterAction()
    }

    /** Taps a point from a screenshot, x and y from 0 to 1000. */
    fun tapPoint(x: Int, y: Int): String {
        if (blocked()) return blockedMsg
        val (sw, sh) = screenSize()
        val px = sw * x.coerceIn(0, 1000) / 1000f
        val py = sh * y.coerceIn(0, 1000) / 1000f
        if (!gesture(px, py, px, py, 60)) return "Tap nahi hua."
        return "Point par tap kiya.\n" + screenAfterAction()
    }

    private fun click(node: AccessibilityNodeInfo): Boolean {
        if (node.isClickable && node.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true
        val r = Rect()
        node.getBoundsInScreen(r)
        val (sw, sh) = screenSize()
        var c = node.parent
        var depth = 0
        while (c != null && depth < 4) {
            if (c.isClickable) {
                val pr = Rect()
                c.getBoundsInScreen(pr)
                if (pr.contains(r.centerX(), r.centerY()) && pr.width().toLong() * pr.height() < sw.toLong() * sh * 0.4) {
                    if (c.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true
                }
                break
            }
            c = c.parent
            depth++
        }
        if (r.isEmpty) return false
        return gesture(r.exactCenterX(), r.exactCenterY(), r.exactCenterX(), r.exactCenterY(), 60)
    }

    fun typeText(text: String, target: String, submit: Boolean = false): String {
        if (blocked()) return blockedMsg
        val cur = snapshot()
        var node: AccessibilityNodeInfo? = null
        if (target.isNotBlank()) {
            val r = pick(target, cur, target.trim().toIntOrNull() == null)
            if (r is String) return r
            node = (r as El).node
            if (!node.isEditable) {
                click(node)
                SystemClock.sleep(400)
                node = rootInActiveWindow?.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
            }
        }
        if (node == null) node = rootInActiveWindow?.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
        if (node == null) {
            val inputs = cur.filter { it.kind == "Input" }
            if (inputs.size > 1) {
                els = cur
                sig = sigOf(cur)
                return "Kai input box hain: " + inputs.take(5).joinToString("; ") { "[${cur.indexOf(it)}] '${it.label}' (${it.pos})" } +
                    ". target mein number do."
            }
            node = inputs.firstOrNull()?.node
        }
        val n = node ?: return "Type karne ki jagah (input box) nahi mili."
        if (n.isPassword) return "Password field mein main type nahi karti/karta."
        val args = Bundle()
        args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
        if (!n.isFocused) n.performAction(AccessibilityNodeInfo.ACTION_FOCUS)
        if (!n.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)) return "Type nahi hua."
        if (submit) {
            SystemClock.sleep(250)
            val ok = Build.VERSION.SDK_INT >= 30 &&
                n.performAction(AccessibilityNodeInfo.AccessibilityAction.ACTION_IME_ENTER.id)
            return (if (ok) "Likh kar Enter / Search daba diya.\n" else "Likh diya, par Enter nahi dabaa. Suggestion ya search button tap karo.\n") + screenAfterAction()
        }
        return "Likh diya.\n" + screenAfterAction()
    }

    fun scroll(direction: String): String {
        if (blocked()) return blockedMsg
        val d = direction.lowercase()
        if (d == "up" || d == "down") {
            val all = ArrayList<AccessibilityNodeInfo>()
            for (r in roots()) collectScrollable(r, all, 0)
            val best = all.maxByOrNull { val r = Rect(); it.getBoundsInScreen(r); r.width() * r.height() }
            val action = if (d == "down") AccessibilityNodeInfo.ACTION_SCROLL_FORWARD else AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD
            if (best != null && best.performAction(action)) return "Scroll kiya.\n" + screenAfterAction()
        }
        val (sw, sh) = screenSize()
        val w = sw.toFloat()
        val h = sh.toFloat()
        val ok = when (d) {
            "down" -> gesture(w / 2, h * 0.72f, w / 2, h * 0.28f, 350)
            "up" -> gesture(w / 2, h * 0.28f, w / 2, h * 0.72f, 350)
            "left" -> gesture(w * 0.85f, h / 2, w * 0.15f, h / 2, 300)
            "right" -> gesture(w * 0.15f, h / 2, w * 0.85f, h / 2, 300)
            else -> return "Direction up, down, left ya right."
        }
        return if (ok) "Scroll kiya.\n" + screenAfterAction() else "Scroll nahi hua."
    }

    private fun collectScrollable(n: AccessibilityNodeInfo, out: MutableList<AccessibilityNodeInfo>, depth: Int) {
        if (depth > 45) return
        if (n.isScrollable && n.isVisibleToUser) out.add(n)
        for (i in 0 until n.childCount) n.getChild(i)?.let { collectScrollable(it, out, depth + 1) }
    }

    private fun gesture(x1: Float, y1: Float, x2: Float, y2: Float, ms: Long): Boolean {
        val path = Path()
        path.moveTo(x1, y1)
        if (x1 != x2 || y1 != y2) path.lineTo(x2, y2)
        val g = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(path, 0, ms))
            .build()
        return dispatchGesture(g, null, null)
    }

    fun press(button: String): String {
        val action = when (button.lowercase()) {
            "back" -> GLOBAL_ACTION_BACK
            "home" -> GLOBAL_ACTION_HOME
            "recents" -> GLOBAL_ACTION_RECENTS
            "notifications" -> GLOBAL_ACTION_NOTIFICATIONS
            "quick_settings" -> GLOBAL_ACTION_QUICK_SETTINGS
            "lock" -> if (Build.VERSION.SDK_INT >= 28) GLOBAL_ACTION_LOCK_SCREEN else return "Is phone par lock nahi hota."
            "screenshot" -> if (Build.VERSION.SDK_INT >= 28) GLOBAL_ACTION_TAKE_SCREENSHOT else return "Is phone par nahi hota."
            "power" -> GLOBAL_ACTION_POWER_DIALOG
            else -> return "Button: back, home, recents, notifications, quick_settings, lock, screenshot, power."
        }
        if (!performGlobalAction(action)) return "Nahi hua."
        return if (button.lowercase() in listOf("back", "home", "recents", "notifications", "quick_settings")) "Ho gaya.\n" + screenAfterAction() else "Ho gaya."
    }

    /** Finds a visible element whose text, description or id contains one of the words, and taps it. */
    fun clickAny(words: List<String>, timeoutMs: Long, pkgPrefix: String? = null): Boolean {
        val end = SystemClock.elapsedRealtime() + timeoutMs
        while (true) {
            val root = rootInActiveWindow
            if (root != null && (pkgPrefix == null || root.packageName?.toString()?.startsWith(pkgPrefix) == true)) {
                val all = ArrayList<AccessibilityNodeInfo>()
                walkAll(root, all, 0)
                val hit = all.firstOrNull { n ->
                    val t = (n.text?.toString().orEmpty() + " " + n.contentDescription?.toString().orEmpty() + " " +
                        n.viewIdResourceName.orEmpty()).lowercase()
                    words.any { t.contains(it) }
                }
                if (hit != null && click(hit)) return true
            }
            if (SystemClock.elapsedRealtime() > end) return false
            SystemClock.sleep(400)
        }
    }

    private fun walkAll(n: AccessibilityNodeInfo, out: MutableList<AccessibilityNodeInfo>, depth: Int) {
        if (depth > 45 || out.size > 400) return
        if (n.isVisibleToUser) out.add(n)
        for (i in 0 until n.childCount) n.getChild(i)?.let { walkAll(it, out, depth + 1) }
    }

    /** Switches a Quick Settings tile (Wi-Fi, Bluetooth, hotspot...) by opening the panel and tapping it. */
    fun quickToggle(words: List<String>): String {
        if (!performGlobalAction(GLOBAL_ACTION_QUICK_SETTINGS)) return "Quick settings nahi khule."
        SystemClock.sleep(900)
        var ok = clickAny(words, 1200)
        if (!ok) {
            val w = resources.displayMetrics.widthPixels.toFloat()
            val h = resources.displayMetrics.heightPixels.toFloat()
            gesture(w * 0.85f, h * 0.3f, w * 0.15f, h * 0.3f, 300)
            SystemClock.sleep(700)
            ok = clickAny(words, 1200)
        }
        SystemClock.sleep(500)
        performGlobalAction(GLOBAL_ACTION_BACK)
        SystemClock.sleep(200)
        performGlobalAction(GLOBAL_ACTION_BACK)
        return if (ok) "Ho gaya (quick settings se)." else "Quick settings mein ye button nahi mila. User ko khud karne ko bolo."
    }

    // ---------------------------------------------------------------- PIN pad on the lock screen

    private fun allRoots(): List<AccessibilityNodeInfo> {
        val out = ArrayList<AccessibilityNodeInfo>()
        try {
            windows.sortedByDescending { it.layer }.forEach { w -> w.root?.let { out.add(it) } }
        } catch (_: Exception) {
        }
        rootInActiveWindow?.let { out.add(it) }
        return out
    }

    private fun findAll(n: AccessibilityNodeInfo, out: MutableList<AccessibilityNodeInfo>, depth: Int) {
        if (depth > 40 || out.size > 300) return
        if (n.isVisibleToUser) out.add(n)
        for (i in 0 until n.childCount) n.getChild(i)?.let { findAll(it, out, depth + 1) }
    }

    private fun pinKeys(): Map<Char, AccessibilityNodeInfo> {
        val nodes = ArrayList<AccessibilityNodeInfo>()
        for (r in allRoots()) findAll(r, nodes, 0)
        val keys = HashMap<Char, AccessibilityNodeInfo>()
        for (d in '0'..'9') {
            val byId = nodes.firstOrNull { it.viewIdResourceName?.endsWith(":id/key$d") == true }
            val byText = nodes.firstOrNull {
                (it.text?.toString()?.trim() == d.toString() || it.contentDescription?.toString()?.trim() == d.toString()) &&
                    it.packageName?.toString()?.contains("systemui") == true
            }
            (byId ?: byText)?.let { keys[d] = it }
        }
        return keys
    }

    private fun tapNode(n: AccessibilityNodeInfo) {
        val r = Rect()
        n.getBoundsInScreen(r)
        gesture(r.exactCenterX(), r.exactCenterY(), r.exactCenterX(), r.exactCenterY(), 50)
    }

    /** Types the PIN on the lock screen keypad. The PIN is never logged or sent anywhere. */
    fun enterPin(pin: String): Boolean {
        var keys = pinKeys()
        if (keys.size < 10) {
            // keypad not open yet: swipe up to show it
            val (sw, sh) = screenSize()
            gesture(sw / 2f, sh * 0.85f, sw / 2f, sh * 0.3f, 250)
            SystemClock.sleep(900)
            keys = pinKeys()
        }
        if (keys.size < 10) return false
        for (d in pin) {
            val k = keys[d] ?: return false
            tapNode(k)
            SystemClock.sleep(140)
        }
        SystemClock.sleep(600)
        val kg = getSystemService(android.app.KeyguardManager::class.java)
        if (kg.isKeyguardLocked) {
            val nodes = ArrayList<AccessibilityNodeInfo>()
            for (r in allRoots()) findAll(r, nodes, 0)
            nodes.firstOrNull { n ->
                val id = n.viewIdResourceName.orEmpty()
                val dsc = (n.contentDescription?.toString() ?: n.text?.toString() ?: "").lowercase()
                id.endsWith(":id/key_enter") || dsc == "enter" || dsc == "ok" || dsc == "done" || dsc == "confirm"
            }?.let { tapNode(it) }
        }
        return true
    }

    // ---------------------------------------------------------------- music / video results

    private val durationRx = Regex("(\\d+:\\d{2})|minute|second|views|मिनट|सेकंड|व्यू")

    /** Taps the first search result that looks like the song/video asked for. */
    fun playFirstResult(query: String): Boolean {
        if (blocked()) return false
        val (_, sh) = screenSize()
        val tokens = query.lowercase().split(Regex("[^\\p{L}\\p{N}]+")).filter { it.length >= 3 }
        val r = Rect()
        val cands = snapshot().filter { e ->
            if (e.kind != "Button") return@filter false
            e.node.getBoundsInScreen(r)
            r.top > sh * 0.14 && r.bottom < sh * 0.9 && r.height() > sh * 0.04
        }
        fun top(e: El): Int {
            e.node.getBoundsInScreen(r)
            return r.top
        }
        val byName = cands.filter { e -> val l = e.label.lowercase(); tokens.isNotEmpty() && tokens.count { l.contains(it) } >= minOf(2, tokens.size) }
        val byDuration = cands.filter { durationRx.containsMatchIn(it.label.lowercase()) }
        val pick = (byName.minByOrNull { top(it) } ?: byDuration.minByOrNull { top(it) }) ?: return false
        return click(pick.node)
    }

    // ---------------------------------------------------------------- WhatsApp chat on screen

    class ChatMsg(val incoming: Boolean, val text: String)

    /** If a WhatsApp chat is open on screen: its title and the visible messages (incoming = left side). */
    fun whatsappChat(): Pair<String, List<ChatMsg>>? {
        val root = rootInActiveWindow ?: return null
        val pkg = root.packageName?.toString() ?: return null
        if (!pkg.startsWith("com.whatsapp")) return null
        val titleNode = root.findAccessibilityNodeInfosByViewId("$pkg:id/conversation_contact_name").firstOrNull()
            ?: root.findAccessibilityNodeInfosByViewId("$pkg:id/conversation_title").firstOrNull()
            ?: return null
        val title = titleNode.text?.toString()?.trim().orEmpty()
        if (title.isEmpty()) return null
        val (sw, _) = screenSize()
        val nodes = root.findAccessibilityNodeInfosByViewId("$pkg:id/message_text").filter { it.isVisibleToUser }
        val msgs = ArrayList<ChatMsg>()
        for (n in nodes) {
            val t = n.text?.toString()?.trim().orEmpty()
            if (t.isEmpty()) continue
            val r = Rect()
            n.getBoundsInScreen(r)
            msgs.add(ChatMsg(r.left < sw - r.right, t))
        }
        return title to msgs
    }

    /** Types a message in the open WhatsApp chat and presses Send. */
    fun sendInOpenChat(text: String): Boolean {
        val root = rootInActiveWindow ?: return false
        val pkg = root.packageName?.toString() ?: return false
        if (!pkg.startsWith("com.whatsapp")) return false
        val entry = root.findAccessibilityNodeInfosByViewId("$pkg:id/entry").firstOrNull() ?: return false
        val args = Bundle()
        args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
        entry.performAction(AccessibilityNodeInfo.ACTION_FOCUS)
        if (!entry.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)) return false
        SystemClock.sleep(250)
        return waitAndClickSend(pkg, 2500)
    }

    /** Waits for WhatsApp's chat to open, then presses its Send button. */
    fun waitAndClickSend(pkg: String, timeoutMs: Long): Boolean {
        val end = SystemClock.elapsedRealtime() + timeoutMs
        var first = true
        while (SystemClock.elapsedRealtime() < end) {
            if (!first) SystemClock.sleep(400)
            first = false
            val root = rootInActiveWindow ?: continue
            if (root.packageName?.toString() != pkg) continue
            val byId = root.findAccessibilityNodeInfosByViewId("$pkg:id/send")
            val btn = byId.firstOrNull { it.isVisibleToUser } ?: run {
                val all = ArrayList<AccessibilityNodeInfo>()
                walkAll(root, all, 0)
                all.firstOrNull {
                    val d = it.contentDescription?.toString()?.lowercase().orEmpty()
                    d == "send" || d == "भेजें"
                }
            }
            if (btn != null && click(btn)) return true
        }
        return false
    }

    /** Taps WhatsApp's voice or video call button in the chat's top bar. */
    fun tapCallButton(pkg: String, video: Boolean, timeoutMs: Long): Boolean {
        val exact = if (video) listOf("video call", "वीडियो कॉल") else listOf("voice call", "audio call", "वॉइस कॉल")
        val ids = if (video) listOf("video_call", "videocall") else listOf("voice_call", "audio_call", "voip_call", "menuitem_call")
        val h = resources.displayMetrics.heightPixels
        val end = SystemClock.elapsedRealtime() + timeoutMs
        var first = true
        while (SystemClock.elapsedRealtime() < end) {
            if (!first) SystemClock.sleep(400)
            first = false
            val root = rootInActiveWindow ?: continue
            if (root.packageName?.toString() != pkg) continue
            val all = ArrayList<AccessibilityNodeInfo>()
            walkAll(root, all, 0)
            val r = Rect()
            fun label(n: AccessibilityNodeInfo) = (n.contentDescription ?: n.text)?.toString()?.lowercase()?.trim().orEmpty()
            val top = all.filter { it.isVisibleToUser && run { it.getBoundsInScreen(r); r.top < h * 0.2 } }
            val hit = top.firstOrNull { n -> label(n) in exact || ids.any { id -> n.viewIdResourceName.orEmpty().endsWith(id) } }
            if (hit != null && click(hit)) return true
            // newer layout: one "Call" button that opens a voice / video choice
            val one = top.firstOrNull { label(it) == "call" || label(it) == "कॉल" }
            if (one != null && click(one)) {
                SystemClock.sleep(800)
                val menu = ArrayList<AccessibilityNodeInfo>()
                rootInActiveWindow?.let { walkAll(it, menu, 0) }
                val opt = menu.firstOrNull { it.isVisibleToUser && label(it) in exact }
                if (opt != null && click(opt)) return true
                if (!video) return true
                performGlobalAction(GLOBAL_ACTION_BACK)
            }
        }
        return false
    }

    /** Screenshot as a JPEG (Android 11+). 0 = default: fastMode 768/q60, else 1024/q70. */
    fun screenshot(maxSide: Int = 0, quality: Int = 0, cb: (ByteArray?) -> Unit) {
        val ms = if (maxSide > 0) maxSide else if (fastMode) 768 else 1024
        val q = if (quality > 0) quality else if (fastMode) 60 else 70
        if (Build.VERSION.SDK_INT < 30) {
            cb(null)
            return
        }
        takeScreenshot(Display.DEFAULT_DISPLAY, mainExecutor, object : AccessibilityService.TakeScreenshotCallback {
            override fun onSuccess(result: AccessibilityService.ScreenshotResult) {
                try {
                    val hw = Bitmap.wrapHardwareBuffer(result.hardwareBuffer, result.colorSpace)
                    val bmp = hw?.copy(Bitmap.Config.ARGB_8888, false)
                    result.hardwareBuffer.close()
                    if (bmp == null) {
                        cb(null)
                        return
                    }
                    val scale = ms.toFloat() / maxOf(bmp.width, bmp.height)
                    val small = if (scale < 1f)
                        Bitmap.createScaledBitmap(bmp, (bmp.width * scale).toInt(), (bmp.height * scale).toInt(), true)
                    else bmp
                    val bos = ByteArrayOutputStream()
                    small.compress(Bitmap.CompressFormat.JPEG, q, bos)
                    cb(bos.toByteArray())
                } catch (e: Exception) {
                    cb(null)
                }
            }

            override fun onFailure(errorCode: Int) {
                cb(null)
            }
        })
    }
}
