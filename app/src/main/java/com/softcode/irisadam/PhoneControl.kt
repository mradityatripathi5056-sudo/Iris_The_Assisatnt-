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
 * Accessibility service: lets Iris/Adam read the screen, tap, type, scroll and press system buttons.
 * Refuses to act inside banking, UPI, payment and trading apps.
 */
class PhoneControl : AccessibilityService() {

    companion object {
        @Volatile
        var instance: PhoneControl? = null

        private val BLOCKED = listOf(
            "paytm", "phonepe", "com.google.android.apps.nbu.paisa", "bhim", "upi", "bank", "sbi",
            "hdfc", "icici", "axis", "kotak", "yono", "mobikwik", "dreamplug", "cred", "groww",
            "zerodha", "upstox", "angelbroking", "angelone", "dhan", "metatrader", "net.metaquotes",
            "amazon.pay", "freecharge", "bajajfinserv", "pnb", "canara", "bankofbaroda", "unionbank"
        )
    }

    @Volatile
    private var nodes: List<AccessibilityNodeInfo> = emptyList()

    override fun onServiceConnected() {
        instance = this
        EventLog.add("Phone control (Accessibility) on")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

    override fun onInterrupt() {}

    override fun onUnbind(intent: Intent?): Boolean {
        instance = null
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

    fun readScreen(): String {
        if (blocked()) return blockedMsg
        val root = rootInActiveWindow ?: return "Screen nahi padh paaye (koi window nahi mili)."
        val out = ArrayList<AccessibilityNodeInfo>()
        walk(root, out, 0)
        nodes = out
        val sb = StringBuilder("App: ").append(root.packageName).append('\n')
        for (i in out.indices) {
            sb.append('[').append(i).append("] ").append(describe(out[i])).append('\n')
            if (sb.length > 7000) {
                sb.append("... (aur bhi hai, scroll karke dekho)")
                break
            }
        }
        if (out.isEmpty()) sb.append("Screen par padhne layak kuch nahi mila. look_at_screen try karo.")
        return sb.toString()
    }

    private fun walk(n: AccessibilityNodeInfo, out: MutableList<AccessibilityNodeInfo>, depth: Int) {
        if (depth > 45 || out.size >= 220) return
        if (!n.isVisibleToUser) return
        val text = n.text?.toString()?.trim().orEmpty()
        val desc = n.contentDescription?.toString()?.trim().orEmpty()
        val useful = text.isNotEmpty() || desc.isNotEmpty() || n.isEditable || n.isCheckable ||
            (n.isClickable && !n.viewIdResourceName.isNullOrEmpty())
        if (useful) out.add(n)
        for (i in 0 until n.childCount) {
            val c = n.getChild(i) ?: continue
            walk(c, out, depth + 1)
        }
    }

    private fun describe(n: AccessibilityNodeInfo): String {
        if (n.isPassword) return "Password field (chhupa hua, isme kuch mat bharo)"
        val text = n.text?.toString()?.trim().orEmpty()
        val desc = n.contentDescription?.toString()?.trim().orEmpty()
        val id = n.viewIdResourceName?.substringAfter(":id/").orEmpty()
        var label = when {
            text.isNotEmpty() -> text
            desc.isNotEmpty() -> desc
            else -> id
        }
        if (label.length > 90) label = label.take(90) + "..."
        label = label.replace('\n', ' ')
        return when {
            n.isEditable -> {
                val hint = n.hintText?.toString().orEmpty()
                "Input" + (if (hint.isNotEmpty()) " ($hint)" else "") + ": '" + text + "'"
            }
            n.isCheckable -> (if (n.isChecked) "Switch ON: " else "Switch OFF: ") + label
            n.isClickable -> "Button: $label"
            else -> "Text: $label"
        }
    }

    // ---------------------------------------------------------------- acting

    private fun find(target: String): AccessibilityNodeInfo? {
        val t = target.trim()
        if (t.isEmpty()) return null
        t.toIntOrNull()?.let { idx -> return nodes.getOrNull(idx) }
        val root = rootInActiveWindow ?: return null
        val found = root.findAccessibilityNodeInfosByText(t).filter { it.isVisibleToUser }
        val exact = found.firstOrNull {
            it.text?.toString()?.equals(t, true) == true || it.contentDescription?.toString()?.equals(t, true) == true
        }
        if (exact != null) return exact
        if (found.isNotEmpty()) return found.firstOrNull { it.isClickable } ?: found[0]
        val all = ArrayList<AccessibilityNodeInfo>()
        walk(root, all, 0)
        val low = t.lowercase()
        return all.firstOrNull {
            it.viewIdResourceName?.lowercase()?.contains(low) == true ||
                it.contentDescription?.toString()?.lowercase()?.contains(low) == true
        }
    }

    fun tap(target: String): String {
        if (blocked()) return blockedMsg
        val node = find(target) ?: return "'$target' screen par nahi mila. Pehle read_screen karo."
        return if (click(node)) "Tap kar diya." else "Tap nahi hua."
    }

    private fun click(node: AccessibilityNodeInfo): Boolean {
        var c: AccessibilityNodeInfo? = node
        while (c != null && !c.isClickable) c = c.parent
        if (c != null && c.performAction(AccessibilityNodeInfo.ACTION_CLICK)) return true
        val r = Rect()
        node.getBoundsInScreen(r)
        return gesture(r.exactCenterX(), r.exactCenterY(), r.exactCenterX(), r.exactCenterY(), 60)
    }

    fun typeText(text: String, target: String): String {
        if (blocked()) return blockedMsg
        var node: AccessibilityNodeInfo? = if (target.isNotBlank()) find(target) else null
        if (node != null && !node.isEditable) {
            click(node)
            SystemClock.sleep(400)
            node = rootInActiveWindow?.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
        }
        if (node == null) node = rootInActiveWindow?.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
        if (node == null) {
            val all = ArrayList<AccessibilityNodeInfo>()
            rootInActiveWindow?.let { walk(it, all, 0) }
            node = all.firstOrNull { it.isEditable }
        }
        val n = node ?: return "Type karne ki jagah (input box) nahi mili."
        if (n.isPassword) return "Password field mein main type nahi karti/karta."
        val args = Bundle()
        args.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text)
        if (!n.isFocused) n.performAction(AccessibilityNodeInfo.ACTION_FOCUS)
        return if (n.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)) "Likh diya." else "Type nahi hua."
    }

    fun scroll(direction: String): String {
        if (blocked()) return blockedMsg
        val d = direction.lowercase()
        if (d == "up" || d == "down") {
            val all = ArrayList<AccessibilityNodeInfo>()
            rootInActiveWindow?.let { collectScrollable(it, all, 0) }
            val best = all.maxByOrNull { val r = Rect(); it.getBoundsInScreen(r); r.width() * r.height() }
            val action = if (d == "down") AccessibilityNodeInfo.ACTION_SCROLL_FORWARD else AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD
            if (best != null && best.performAction(action)) return "Scroll kar diya."
        }
        val w = resources.displayMetrics.widthPixels.toFloat()
        val h = resources.displayMetrics.heightPixels.toFloat()
        val ok = when (d) {
            "down" -> gesture(w / 2, h * 0.72f, w / 2, h * 0.28f, 350)
            "up" -> gesture(w / 2, h * 0.28f, w / 2, h * 0.72f, 350)
            "left" -> gesture(w * 0.85f, h / 2, w * 0.15f, h / 2, 300)
            "right" -> gesture(w * 0.15f, h / 2, w * 0.85f, h / 2, 300)
            else -> return "Direction up, down, left ya right."
        }
        return if (ok) "Scroll kar diya." else "Scroll nahi hua."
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
        return if (performGlobalAction(action)) "Ho gaya." else "Nahi hua."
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

    /** Waits for WhatsApp's chat to open, then presses its Send button. */
    fun waitAndClickSend(pkg: String, timeoutMs: Long): Boolean {
        val end = SystemClock.elapsedRealtime() + timeoutMs
        while (SystemClock.elapsedRealtime() < end) {
            SystemClock.sleep(500)
            val root = rootInActiveWindow ?: continue
            if (root.packageName?.toString() != pkg) continue
            val byId = root.findAccessibilityNodeInfosByViewId("$pkg:id/send")
            val btn = byId.firstOrNull { it.isVisibleToUser } ?: run {
                val all = ArrayList<AccessibilityNodeInfo>()
                walk(root, all, 0)
                all.firstOrNull {
                    val d = it.contentDescription?.toString()?.lowercase().orEmpty()
                    d == "send" || d == "भेजें"
                }
            }
            if (btn != null && click(btn)) return true
        }
        return false
    }

    /** Screenshot as a small JPEG (Android 11+). */
    fun screenshot(cb: (ByteArray?) -> Unit) {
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
                    val scale = 1024f / maxOf(bmp.width, bmp.height)
                    val small = if (scale < 1f)
                        Bitmap.createScaledBitmap(bmp, (bmp.width * scale).toInt(), (bmp.height * scale).toInt(), true)
                    else bmp
                    val bos = ByteArrayOutputStream()
                    small.compress(Bitmap.CompressFormat.JPEG, 70, bos)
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
