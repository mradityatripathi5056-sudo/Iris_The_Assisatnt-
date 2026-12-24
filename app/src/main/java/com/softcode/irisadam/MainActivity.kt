package com.softcode.irisadam

import android.Manifest
import android.app.Activity
import android.app.AlarmManager
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.text.InputType
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import java.io.ByteArrayOutputStream
import java.io.File

/** Main screen: animated Nova/Adam, chat with typed commands, setup and permissions. */
class MainActivity : Activity() {

    private lateinit var prefs: Prefs
    private lateinit var statusTv: TextView
    private lateinit var statusDot: View
    private lateinit var startBtn: Button
    private lateinit var avatar: PortraitView
    private lateinit var nameTv: TextView
    private lateinit var irisTab: Button
    private lateinit var adamTab: Button
    private lateinit var chatBox: LinearLayout
    private lateinit var scroll: ScrollView
    private lateinit var input: EditText
    private lateinit var logTv: TextView
    private val fields = HashMap<String, View>()
    private val permRows = ArrayList<Pair<TextView, () -> Boolean>>()
    private val ui = Handler(Looper.getMainLooper())
    private var persona = "Nova"
    private var pendingPhoto: ByteArray? = null
    private lateinit var attachRow: LinearLayout
    private lateinit var attachImg: ImageView
    private val pages = ArrayList<View>()
    private val navBtns = ArrayList<Button>()
    private lateinit var emptyState: LinearLayout

    private val logListener: (String) -> Unit = { line -> ui.post { appendLog(line) } }
    private val statusListener: (String) -> Unit = { s -> ui.post { setStatus(s); refreshStart() } }
    private val chatListener: (EventLog.Line) -> Unit = { l -> ui.post { addBubble(l) } }

    /** Status text plus a coloured dot: amber thinking/connecting, cyan listening, ink speaking, green ready. */
    private fun setStatus(s: String) {
        if (!::statusTv.isInitialized) return
        statusTv.text = s
        if (!::statusDot.isInitialized) return
        val low = s.lowercase()
        val col = when {
            low.contains("thinking") || low.contains("connecting") || low.contains("loading") -> Theme.amber
            low.contains("speaking") -> Theme.ink
            low.contains("listening") -> Theme.accent
            low.contains("blocked") || low.contains("permission") -> Theme.bad
            low.startsWith("say") -> Theme.good
            else -> Theme.muted
        }
        statusDot.background = box(col, 4)
    }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        EventLog.init(this)
        @Suppress("DEPRECATION")
        window.statusBarColor = Theme.bg
        @Suppress("DEPRECATION")
        window.navigationBarColor = Theme.bg
        setContentView(build())
    }

    override fun onResume() {
        super.onResume()
        EventLog.listen(logListener)
        EventLog.listenStatus(statusListener)
        EventLog.listenChat(chatListener)
        logTv.text = EventLog.all().takeLast(80).joinToString("\n")
        chatBox.removeAllViews()
        EventLog.chatLines().takeLast(40).forEach { addBubble(it, false) }
        scroll.post { scroll.scrollTo(0, chatBox.bottom) }
        ui.removeCallbacks(meter)
        ui.post(meter)
        emptyState.visibility = if (chatBox.childCount == 0) View.VISIBLE else View.GONE
        setStatus(EventLog.status)
        Diag.takePendingCrash()?.let {
            EventLog.add("The app crashed last time: $it")
            toast("The app crashed last time. See Settings → Diagnostics for details.")
        }
        if (prefs.wantOn && !accessibilityOn() && A11y.canSelfEnable(this)) {
            Thread { A11y.selfEnable(applicationContext) }.start()
            EventLog.add("Accessibility was off; turned it back on")
        }
        // Nova was on before (app update, phone restart, or the phone stopped her): start again
        if (prefs.wantOn && !AssistantService.running && prefs.apiKey.isNotBlank() &&
            checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        ) {
            try {
                AssistantService.start(this)
                EventLog.add("Nova restarted automatically")
                ui.postDelayed({ refreshStart() }, 600)
            } catch (e: Exception) {
                EventLog.add("Nova could not start: ${e.message}")
            }
        }
        refreshPerms()
        refreshStart()
    }

    override fun onPause() {
        ui.removeCallbacks(meter)
        EventLog.unlisten(logListener)
        EventLog.unlistenStatus(statusListener)
        EventLog.unlistenChat(chatListener)
        super.onPause()
    }

    // ---------------------------------------------------------------- building blocks

    private fun box(color: Int, radius: Int = 8, stroke: Int? = null): GradientDrawable = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
        if (stroke != null) setStroke(dp(1), stroke)
    }

    private fun ripple(content: GradientDrawable, dark: Boolean = false): android.graphics.drawable.RippleDrawable =
        android.graphics.drawable.RippleDrawable(
            ColorStateList.valueOf(if (dark) Color.argb(48, 4, 32, 43) else Color.argb(40, 255, 255, 255)),
            content, null
        )

    private fun text(s: String, size: Float, color: Int, bold: Boolean = false): TextView {
        val t = TextView(this)
        t.text = s
        t.textSize = size
        t.setTextColor(color)
        if (bold) t.setTypeface(t.typeface, Typeface.BOLD)
        return t
    }

    private val medium: Typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)

    private fun button(s: String, filled: Boolean = false, onClick: () -> Unit): Button {
        val b = Button(this)
        b.text = s
        b.setAllCaps(false)
        b.textSize = 14f
        b.typeface = medium
        b.letterSpacing = 0.01f
        b.setTextColor(if (filled) Theme.onAccent else Theme.ink)
        b.background = ripple(box(if (filled) Theme.accent else Color.TRANSPARENT, 12, if (filled) null else Theme.line), filled)
        b.stateListAnimator = null
        b.minHeight = dp(44)
        b.setPadding(dp(16), dp(8), dp(16), dp(8))
        b.setOnClickListener { onClick() }
        return b
    }

    private fun lp(w: Int = ViewGroup.LayoutParams.MATCH_PARENT, h: Int = ViewGroup.LayoutParams.WRAP_CONTENT, top: Int = 0): LinearLayout.LayoutParams {
        val l = LinearLayout.LayoutParams(w, h)
        l.topMargin = dp(top)
        return l
    }

    private fun weighted(left: Int = 0): LinearLayout.LayoutParams {
        val l = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
        l.leftMargin = dp(left)
        return l
    }

    private fun edit(key: String, hint: String, value: String, secret: Boolean = false): EditText {
        val e = EditText(this)
        e.hint = hint
        e.setText(value)
        e.setTextColor(Theme.ink)
        e.setHintTextColor(Theme.muted)
        e.setSingleLine(true)
        e.textSize = 15f
        e.minHeight = dp(48)
        e.backgroundTintList = ColorStateList.valueOf(Theme.line)
        e.inputType = if (secret) InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD else InputType.TYPE_CLASS_TEXT
        fields[key] = e
        return e
    }

    private fun check(key: String, s: String, value: Boolean): CheckBox {
        val c = CheckBox(this)
        c.text = s
        c.textSize = 14f
        c.minHeight = dp(48)
        c.setTextColor(Theme.ink)
        c.buttonTintList = ColorStateList.valueOf(Theme.accent)
        c.isChecked = value
        fields[key] = c
        return c
    }

    private fun spinner(key: String, selected: String): Spinner {
        val sp = Spinner(this)
        sp.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, Prefs.VOICES)
        val i = Prefs.VOICES.indexOf(selected)
        if (i >= 0) sp.setSelection(i)
        sp.minimumHeight = dp(48)
        sp.backgroundTintList = ColorStateList.valueOf(Theme.muted)
        fields[key] = sp
        return sp
    }

    private val choiceValues = HashMap<String, List<String>>()

    /** Spinner whose items have hidden values. */
    private fun choice(key: String, items: List<Pair<String, String>>, selected: String): Spinner {
        val sp = Spinner(this)
        sp.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, items.map { it.first })
        val i = items.indexOfFirst { it.second == selected }
        if (i >= 0) sp.setSelection(i)
        sp.minimumHeight = dp(48)
        sp.backgroundTintList = ColorStateList.valueOf(Theme.muted)
        fields[key] = sp
        choiceValues[key] = items.map { it.second }
        return sp
    }

    private fun sel2(k: String, def: String): String {
        val sp = fields[k] as? Spinner ?: return def
        return choiceValues[k]?.getOrNull(sp.selectedItemPosition) ?: def
    }

    private lateinit var meterTv: TextView
    private lateinit var heardTv: TextView
    private lateinit var testTv: TextView

    private val meter = object : Runnable {
        override fun run() {
            if (AssistantService.running) {
                val bars = (Now.mic * 20).toInt().coerceIn(0, 20)
                meterTv.text = "Mic: " + "|".repeat(bars) + ".".repeat(20 - bars) + if (bars < 3) "  (quiet)" else ""
                heardTv.text = "Wake word heard: " + Now.heard.ifBlank { "-" }
            } else {
                meterTv.text = "Microphone: tap Start, then speak"
            }
            ui.postDelayed(this, 200)
        }
    }

    private fun geminiTest() {
        save(false)
        if (prefs.apiKey.isBlank()) {
            testTv.text = "Enter your API key first."
            return
        }
        testTv.text = "Connecting to Gemini…"
        val t0 = System.currentTimeMillis()
        var g: GeminiLive? = null
        val l = object : GeminiLive.Listener {
            override fun onReady(model: String) {
                val ms = System.currentTimeMillis() - t0
                ui.post { testTv.text = "Gemini connected: $model (${ms} ms). All good." }
                g?.close()
            }
            override fun onAudio(pcm: ByteArray) {}
            override fun onInterrupted() {}
            override fun onTurnComplete() {}
            override fun onInputText(t: String) {}
            override fun onOutputText(t: String) {}
            override fun onToolCall(id: String, name: String, args: org.json.JSONObject) {}
            override fun onSwitched(model: String) {
                ui.post { testTv.text = "First model failed, now trying $model…" }
            }
            override fun onClosed(reason: String, error: Boolean) {
                if (error) ui.post { testTv.text = "Gemini did not connect: $reason" }
            }
        }
        val gl = GeminiLive(this, listOf(prefs.apiKey, prefs.backupKey), prefs.modelList(), prefs.irisVoice, "Test.", Tools.declarations(), prefs.search, l)
        g = gl
        gl.connect()
        ui.postDelayed({
            if (testTv.text.startsWith("Connecting to Gemini")) {
                testTv.text = "No connection within 20 seconds. Check your internet or API key."
                gl.close()
            }
        }, 20000)
    }

    private fun label(s: String): TextView {
        val t = text(s, 12f, Theme.muted)
        t.setPadding(0, dp(10), 0, dp(2))
        return t
    }

    /** A collapsible card. */
    private fun section(parent: LinearLayout, title: String, open: Boolean = false): LinearLayout {
        val head = text((if (open) "−   " else "+   ") + title, 14f, Theme.ink)
        head.typeface = medium
        head.setPadding(dp(16), dp(14), dp(16), dp(14))
        head.background = box(Theme.card, 12, Theme.line)
        parent.addView(head, lp(top = 8))
        val body = LinearLayout(this)
        body.orientation = LinearLayout.VERTICAL
        body.setPadding(dp(16), dp(6), dp(16), dp(16))
        body.background = box(Theme.card, 12, Theme.line)
        body.visibility = if (open) View.VISIBLE else View.GONE
        parent.addView(body)
        head.setOnClickListener {
            val show = body.visibility != View.VISIBLE
            body.visibility = if (show) View.VISIBLE else View.GONE
            head.text = (if (show) "−   " else "+   ") + title
        }
        return body
    }

    // ---------------------------------------------------------------- layout

    private fun showPage(i: Int) {
        pages.forEachIndexed { idx, v -> v.visibility = if (idx == i) View.VISIBLE else View.GONE }
        navBtns.forEachIndexed { idx, b ->
            val sel = idx == i
            b.setTextColor(if (sel) Theme.accent else Theme.muted)
            b.background = ripple(box(if (sel) Theme.card2 else Color.TRANSPARENT, 12, if (sel) Theme.line else null))
        }
        if (i == 3) refreshPerms()
    }

    private fun pageScroll(): Pair<ScrollView, LinearLayout> {
        val sv = ScrollView(this)
        sv.isFillViewport = true
        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.setPadding(dp(16), dp(16), dp(16), dp(32))
        sv.addView(col)
        return sv to col
    }

    private fun pageTitle(parent: LinearLayout, title: String, sub: String) {
        val t = text(title, 20f, Theme.ink, true)
        parent.addView(t)
        val s = text(sub, 12f, Theme.muted)
        s.setPadding(0, dp(4), 0, dp(8))
        parent.addView(s)
    }

    private fun featureCard(parent: LinearLayout, title: String, desc: String, status: String, action: () -> Unit) {
        val card = LinearLayout(this)
        card.orientation = LinearLayout.VERTICAL
        card.setPadding(dp(16), dp(14), dp(16), dp(14))
        card.background = box(Theme.card, 16, Theme.line)
        card.isClickable = true
        card.isFocusable = true
        val head = LinearLayout(this)
        head.gravity = Gravity.CENTER_VERTICAL
        head.addView(text(title, 15f, Theme.ink, true), weighted())
        val pillCol = when {
            status == "Off" || status == "Tap Start" -> Theme.muted
            status.contains("apps") -> Theme.accent
            else -> Theme.good
        }
        val st = text(status, 11f, pillCol, true)
        st.setPadding(dp(8), dp(3), dp(8), dp(3))
        st.background = box(Theme.card2, 10, Theme.line)
        head.addView(st)
        card.addView(head)
        val d = text(desc, 12f, Theme.muted)
        d.setPadding(0, dp(5), 0, 0)
        d.setLineSpacing(0f, 1.25f)
        card.addView(d)
        card.setOnClickListener { action() }
        parent.addView(card, lp(top = 10))
    }

    private fun chip(parent: LinearLayout, label: String, action: () -> Unit) {
        val b = button(label) { action() }
        b.textSize = 12f
        b.minHeight = dp(44)
        parent.addView(b, weighted(4))
    }

    private fun askInChat(prompt: String) {
        showPage(0)
        input.setText(prompt)
        sendTyped()
    }

    private fun build(): View {
        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.background = Theme.textured(this)

        // compact top bar
        val top = LinearLayout(this)
        top.gravity = Gravity.CENTER_VERTICAL
        top.setPadding(dp(16), dp(12), dp(16), dp(10))
        avatar = PortraitView(this, 24f)
        top.addView(avatar, LinearLayout.LayoutParams(dp(44), dp(44)))
        val nameCol = LinearLayout(this)
        nameCol.orientation = LinearLayout.VERTICAL
        nameCol.setPadding(dp(12), 0, dp(8), 0)
        nameTv = text("Nova", 18f, Theme.ink, true)
        nameCol.addView(nameTv)
        val pill = LinearLayout(this)
        pill.gravity = Gravity.CENTER_VERTICAL
        pill.setPadding(dp(8), dp(3), dp(8), dp(3))
        pill.background = box(Theme.card2, 12, Theme.line)
        statusDot = View(this)
        pill.addView(statusDot, LinearLayout.LayoutParams(dp(8), dp(8)))
        statusTv = text(EventLog.status, 12f, Theme.muted)
        statusTv.maxLines = 1
        statusTv.setSingleLine(true)
        statusTv.ellipsize = TextUtils.TruncateAt.END
        pill.addView(statusTv, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { leftMargin = dp(6) })
        nameCol.addView(pill, lp(top = 3))
        top.addView(nameCol, weighted())
        setStatus(EventLog.status)
        val seg = LinearLayout(this)
        seg.setPadding(dp(3), dp(3), dp(3), dp(3))
        seg.background = box(Theme.card, 14, Theme.line)
        irisTab = button("Nova") { pick("Nova") }
        adamTab = button("Adam") { pick("Adam") }
        for (b in listOf(irisTab, adamTab)) {
            b.minHeight = dp(44); b.textSize = 12f
            b.setPadding(dp(10), dp(4), dp(10), dp(4))
        }
        seg.addView(irisTab)
        seg.addView(adamTab)
        top.addView(seg)
        startBtn = button("Start", filled = true) { toggleService() }
        startBtn.minHeight = dp(44)
        startBtn.setPadding(dp(14), dp(6), dp(14), dp(6))
        top.addView(startBtn, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { leftMargin = dp(8) })
        root.addView(top)
        val divider = View(this)
        divider.setBackgroundColor(Theme.line)
        root.addView(divider, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1)))

        val frame = FrameLayout(this)
        root.addView(frame, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        // ---------- CHAT ----------
        val chatPage = LinearLayout(this)
        chatPage.orientation = LinearLayout.VERTICAL
        scroll = ScrollView(this)
        scroll.isFillViewport = true
        chatBox = LinearLayout(this)
        chatBox.orientation = LinearLayout.VERTICAL
        chatBox.setPadding(dp(16), dp(12), dp(16), dp(12))
        scroll.addView(chatBox)
        chatPage.addView(scroll, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        emptyState = LinearLayout(this)
        emptyState.orientation = LinearLayout.VERTICAL
        emptyState.setPadding(dp(24), dp(28), dp(24), dp(8))
        val greet = text("Hi, I'm Nova", 24f, Theme.ink, true)
        greet.gravity = Gravity.CENTER_HORIZONTAL
        emptyState.addView(greet)
        val greetSub = text("Ask me anything, send a photo, or give me a task — I'll handle it.", 13f, Theme.muted)
        greetSub.gravity = Gravity.CENTER_HORIZONTAL
        greetSub.setPadding(0, dp(8), 0, dp(18))
        greetSub.setLineSpacing(0f, 1.3f)
        emptyState.addView(greetSub)
        val chipRow1 = LinearLayout(this)
        chip(chipRow1, "Plan my day") { askInChat("Plan my day: check my calendar, reminders and important messages, then tell me the plan.") }
        chip(chipRow1, "Explain this photo") { showPage(0); pickPhoto() }
        emptyState.addView(chipRow1)
        val chipRow2 = LinearLayout(this)
        chip(chipRow2, "Message someone") { askInChat("I want to message someone. Ask me who and what to say, then send it.") }
        chip(chipRow2, "Set a reminder") { askInChat("Set a reminder for me. Ask me what and when, then set it.") }
        emptyState.addView(chipRow2, lp(top = 8))
        chatPage.addView(emptyState)

        attachRow = LinearLayout(this)
        attachRow.gravity = Gravity.CENTER_VERTICAL
        attachRow.setPadding(dp(16), dp(6), dp(16), dp(2))
        attachRow.visibility = View.GONE
        attachImg = ImageView(this)
        attachImg.scaleType = ImageView.ScaleType.CENTER_CROP
        attachImg.background = box(Theme.card2, 10, Theme.line)
        attachRow.addView(attachImg, LinearLayout.LayoutParams(dp(48), dp(48)))
        attachRow.addView(text("Photo attached — add a question or just send", 12f, Theme.muted), weighted(10))
        val removeBtn = button("✕") { clearPendingPhoto() }
        removeBtn.minWidth = dp(44)
        attachRow.addView(removeBtn)
        chatPage.addView(attachRow)

        val composer = LinearLayout(this)
        composer.gravity = Gravity.CENTER_VERTICAL
        composer.setPadding(dp(12), dp(8), dp(12), dp(12))
        val plus = button("+") { pickPhoto() }
        plus.textSize = 20f
        plus.minWidth = dp(44)
        plus.contentDescription = "Attach photo"
        plus.background = ripple(box(Theme.card, 22, Theme.line))
        composer.addView(plus, LinearLayout.LayoutParams(dp(44), dp(44)))
        input = EditText(this)
        input.hint = "Message Nova…"
        input.setTextColor(Theme.ink)
        input.setHintTextColor(Theme.muted)
        input.textSize = 15f
        input.maxLines = 4
        input.setPadding(dp(16), dp(11), dp(16), dp(11))
        input.background = box(Theme.card, 22, Theme.line)
        input.imeOptions = EditorInfo.IME_ACTION_SEND
        input.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES or InputType.TYPE_TEXT_FLAG_MULTI_LINE
        input.setOnEditorActionListener { _, id, _ ->
            if (id == EditorInfo.IME_ACTION_SEND) { sendTyped(); true } else false
        }
        composer.addView(input, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { leftMargin = dp(8); rightMargin = dp(8) })
        val mic = button("🎙") { talk() }
        mic.textSize = 16f
        mic.minWidth = dp(44)
        mic.contentDescription = "Talk"
        mic.background = ripple(box(Theme.card, 22, Theme.line))
        composer.addView(mic, LinearLayout.LayoutParams(dp(44), dp(44)))
        val send = button("➤", filled = true) { sendTyped() }
        send.textSize = 16f
        send.minWidth = dp(44)
        send.contentDescription = "Send"
        send.background = ripple(box(Theme.accent, 22), true)
        composer.addView(send, LinearLayout.LayoutParams(dp(44), dp(44)).apply { leftMargin = dp(8) })
        chatPage.addView(composer)
        frame.addView(chatPage)
        pages.add(chatPage)

        // ---------- FEATURES ----------
        val (featScroll, featCol) = pageScroll()
        pageTitle(featCol, "Features", "Everything Nova can do for you. Tap a card to try it.")
        featureCard(featCol, "Fast Mode", "Instant replies, compact screen reading and shorter waits — Nova acts first and only double-checks when a step looks failed.", if (prefs.fastMode) "On" else "Off") { showPage(3) }
        featureCard(featCol, "Human Brain", "Understands incomplete sentences, acts first, verifies the result and retries another way if something fails.", "Ready") { askInChat("Use your Human Brain: understand my half-finished request, act first, verify it worked, and retry another way if needed. Ask me what to do.") }
        featureCard(featCol, "App Playbooks", "Built-in know-how for 140+ apps — WhatsApp, Instagram, YouTube, shopping, travel and more — so Nova already knows where things are.", "140+ apps") { askInChat("Which apps do you have playbooks for? List the main ones by category.") }
        featureCard(featCol, "Voice Wake Word", "Say “Nova” or “Adam” anytime and just speak — no need to touch the phone.", if (AssistantService.running) "On" else "Tap Start") { talk() }
        featureCard(featCol, "Photo Understanding", "Send any photo and Nova explains it, reads text, or answers questions about it.", "Ready") { showPage(0); pickPhoto() }
        featureCard(featCol, "Screen Reading — Always On", "Nova looks at the screen before acting. In Fast Mode she reads compactly and verifies only when a step looks failed or uncertain, so tasks stay quick and correct.", if (prefs.screenAlwaysOn) "On" else "Off") { showPage(3) }
        featureCard(featCol, "Phone Control", "Opens apps, taps, types and scrolls for you — complete tasks across apps.", "Ready") { askInChat("Show me what you can control on my phone, then ask what I want done.") }
        featureCard(featCol, "WhatsApp & Calls", "Sends messages, replies, reads chats and makes calls — immediately, without asking again.", "Ready") { askInChat("Check my recent WhatsApp messages and calls, then summarize what needs attention.") }
        featureCard(featCol, "Connectors", "Gmail, Calendar, Drive, GitHub, Spotify and more — open and work in your apps.", "9 apps") { showPage(2) }
        featureCard(featCol, "Automation", "Notification triage, follow-ups, battery saver, meeting and driving modes.", "Ready") { showPage(3) }
        featureCard(featCol, "Memory", "Nova remembers your people, preferences and plans — and learns from corrections.", "On") { askInChat("What do you remember about me?") }
        featureCard(featCol, "Reminders & Calendar", "Alarms, timers, reminders and calendar events by voice or text.", "Ready") { askInChat("What is on my calendar and reminder list today?") }
        featureCard(featCol, "Music", "Plays songs that fit your mood in your music app.", "Ready") { askInChat("Play some good music for right now.") }
        featureCard(featCol, "Daily Brief", "Weather, calendar, reminders, missed calls and important messages in one summary.", "Ready") { askInChat("Give me my daily brief.") }
        frame.addView(featScroll)
        pages.add(featScroll)

        // ---------- CONNECTORS ----------
        val (connScroll, connCol) = pageScroll()
        pageTitle(connCol, "Connectors", "Nova can open these apps and work in them for you. Direct account sync needs your login or API key — Nova never shows a fake “connected” status.")
        val connCard = LinearLayout(this)
        connCard.orientation = LinearLayout.VERTICAL
        connCard.setPadding(dp(16), dp(8), dp(16), dp(8))
        connCard.background = box(Theme.card, 16, Theme.line)
        connectorRow(connCard, "Gmail", "Read, write and send email", "com.google.android.gm", "https://mail.google.com")
        connectorRow(connCard, "Google Calendar", "Events, reminders and your day plan", "com.google.android.calendar", "https://calendar.google.com")
        connectorRow(connCard, "Google Drive", "Files and documents", "com.google.android.apps.docs", "https://drive.google.com")
        connectorRow(connCard, "GitHub", "Repositories, code and issues", "com.github.android", "https://github.com")
        connectorRow(connCard, "Spotify", "Songs and playlists", "com.spotify.music", "https://open.spotify.com")
        connectorRow(connCard, "WhatsApp", "Messages, replies and calls", "com.whatsapp", "https://web.whatsapp.com")
        connectorRow(connCard, "Telegram", "Chats and channels", "org.telegram.messenger", "https://web.telegram.org")
        connectorRow(connCard, "Notion", "Notes and pages", "notion.id", "https://www.notion.so")
        connectorRow(connCard, "Google Maps", "Directions and nearby places", "com.google.android.apps.maps", "https://maps.google.com")
        connCol.addView(connCard, lp(top = 8))
        frame.addView(connScroll)
        pages.add(connScroll)

        // ---------- SETTINGS ----------
        val (setScroll, col) = pageScroll()
        pageTitle(col, "Settings", "Set up Nova once — then just talk to her.")

        val s = section(col, "Assistant & Voice")
        s.addView(label("Gemini API key (aistudio.google.com/apikey)"))
        s.addView(edit("key", "API key", prefs.apiKey, true))
        s.addView(label("Backup API key (optional, used when the limit runs out)"))
        s.addView(edit("key2", "Second API key", prefs.backupKey, true))
        s.addView(label("Models (comma separated, empty = default)"))
        s.addView(edit("model", Prefs.DEFAULT_MODEL, prefs.model))
        s.addView(label("Nova's voice"))
        s.addView(spinner("irisVoice", prefs.irisVoice))
        s.addView(button("Hear Nova's voice") { test("Nova") }, lp(top = 4))
        s.addView(label("Adam's voice"))
        s.addView(spinner("adamVoice", prefs.adamVoice))
        s.addView(button("Hear Adam's voice") { test("Adam") }, lp(top = 4))
        s.addView(label("What should Nova call you?"))
        s.addView(edit("name", "e.g. Aditya", prefs.userName))
        s.addView(label("Confirmation before messages and calls"))
        s.addView(choice("confirm", listOf("Act immediately (ask only for delete / switch off)" to "never", "Ask only when Nova writes it herself" to "smart", "Always ask first" to "always"), prefs.confirmMode))
        s.addView(label("Microphone sensitivity"))
        s.addView(choice("boost", listOf("High (recommended)" to "2", "Very high (from far away)" to "3", "Normal" to "1"), prefs.micBoost.toString()))
        s.addView(check("ns", "Reduce noise (noisy places; quiet voices may be missed)", prefs.noiseSuppress))
        s.addView(label("Music app"))
        s.addView(choice("music", listOf("Automatic (whichever app is installed)" to "auto", "YouTube Music" to "ytmusic", "Spotify" to "spotify", "JioSaavn" to "jiosaavn",
            "Gaana" to "gaana", "Wynk" to "wynk", "Amazon Music" to "amazon"), prefs.musicApp))
        s.addView(check("savage", "Savage mode: sharp comebacks if someone is rude", prefs.savage))
        s.addView(check("lock", "Show Nova on the lock screen", prefs.lockScreen))
        s.addView(check("search", "Fresh information from Google Search", prefs.search))
        s.addView(check("easy", "Easy wake word (more sensitive)", prefs.easyWake))
        s.addView(check("half", "Echo fix: mute mic while Nova speaks", prefs.halfDuplex))
        s.addView(button("Save", filled = true) { save(true) }, lp(top = 8))
        s.addView(button("Clear chat history") {
            EventLog.clearChat()
            chatBox.removeAllViews()
            emptyState.visibility = View.VISIBLE
            toast("Chat history cleared")
        }, lp(top = 6))
        s.addView(button("Clear model limit record") {
            GeminiLive.Health.reset(this)
            toast("All models will be tried again")
        }, lp(top = 6))

        val av = section(col, "Appearance")
        av.addView(text("Choose a photo for Nova / Adam. You can also add two short videos — one idle, one talking — which play while Nova speaks. Applies to the persona selected at the top.", 12f, Theme.muted))
        av.addView(button("Choose photo") { pickMedia("img", "image/*") }, lp(top = 10))
        av.addView(button("Choose idle video") { pickMedia("idle", "video/*") }, lp(top = 6))
        av.addView(button("Choose talking video") { pickMedia("talk", "video/*") }, lp(top = 6))
        av.addView(button("Remove avatar (default)") {
            Avatar.clear(this, persona)
            avatar.load()
            toast("Default avatar restored")
        }, lp(top = 6))

        val a = section(col, "Messages & Calls")
        a.addView(check("annMsgs", "Read new WhatsApp messages aloud", prefs.announceMsgs))
        a.addView(check("annGroups", "Also read group messages", prefs.announceGroups))
        a.addView(check("annCalls", "Announce incoming calls (answer / reject)", prefs.announceCalls))
        a.addView(label("Quiet hours (start and end, HH:MM)"))
        val q = LinearLayout(this)
        q.addView(edit("qs", "23:00", prefs.quietStart), weighted())
        q.addView(edit("qe", "07:00", prefs.quietEnd), weighted(8))
        a.addView(q)
        a.addView(check("busy", "Busy mode: auto-reply once to personal chats", prefs.busyOn))
        a.addView(label("Busy reply message (“Nova” is added at the end)"))
        a.addView(edit("busyMsg", "I'm busy right now…", prefs.busyMsg))
        a.addView(label("Morning brief time (HH:MM, empty = off)"))
        a.addView(edit("brief", "07:30", prefs.briefTime))
        a.addView(button("Save", filled = true) { save(true) }, lp(top = 8))

        val au = section(col, "Automation")
        au.addView(check("fastMode", "Fast Mode (recommended): instant replies, compact screen checks, shorter waits", prefs.fastMode))
        au.addView(check("screenAlways", "Screen Reading Always On: look before acting and verify the result", prefs.screenAlwaysOn))
        au.addView(check("triage", "Notification triage: important messages first, summary for the rest", prefs.notifTriage))
        au.addView(check("followUp", "Follow-up: remind me about missed calls and unanswered messages", prefs.followUp))
        au.addView(check("batteryAuto", "Battery saver automatically when battery is low", prefs.batterySaverAuto))
        au.addView(check("meetDrive", "Meeting / Driving mode: Do Not Disturb + busy reply automatically", prefs.meetingDrivingAuto))
        au.addView(text("Morning brief, busy reply and quiet hours are under Messages & Calls. Nova never reads banking, UPI, OTP or password screens.", 12f, Theme.muted))
        au.addView(button("Save", filled = true) { save(true) }, lp(top = 8))

        val u = section(col, "Privacy & Safety")
        u.addView(text(
            "Nova cannot recognise people by voice, so she unlocks only when you also say your code word " +
                "(for example: “Nova, unlock karo, mango”). Type your PIN here — never say it aloud. " +
                "The PIN is encrypted in the phone Keystore and never sent anywhere. After two failed attempts she stops automatically.",
            12f, Theme.muted
        ))
        u.addView(check("pinOn", "Unlock with PIN", prefs.pinUnlock))
        u.addView(label(if (Vault.hasPin(this)) "PIN (saved — type a new one to change it)" else "Phone PIN"))
        val pinEt = edit("pin", "Digits only", "", true)
        pinEt.inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
        u.addView(pinEt)
        u.addView(label("Code word (a word you don't use in normal conversation)"))
        u.addView(edit("code", "e.g. mango", prefs.codeWord))
        u.addView(button("Save", filled = true) { savePin() }, lp(top = 8))
        u.addView(button("Remove PIN") {
            Vault.clear(this)
            prefs.pinUnlock = false
            (fields["pinOn"] as? CheckBox)?.isChecked = false
            toast("PIN removed")
        }, lp(top = 6))

        val p = section(col, "Permissions")
        permRow(p, "Microphone, contacts, SMS, calls, calendar, photos", {
            val need = basePerms().filter { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }
            if (need.isNotEmpty()) requestPermissions(need.toTypedArray(), 1)
        }) { basePerms().all { checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED } }
        permRow(p, "Phone control (Accessibility)", {
            try {
                startActivity(A11y.settingsIntent(this))
            } catch (e: Exception) {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
            toast("Turn on “Nova & Adam phone control”. If you see “Restricted setting”, open App info → ⋮ → Allow restricted settings.")
        }) { accessibilityOn() }
        permRow(p, "Nova re-enables Accessibility herself (optional)", { adbHelp() }) { A11y.canSelfEnable(this) }
        permRow(p, "Read notifications (WhatsApp, calls)", {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }) { notifAccessOn() }
        permRow(p, "Battery: allow running in background", {
            try {
                startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName")))
            } catch (e: Exception) {
                startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            }
        }) { getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(packageName) }
        permRow(p, "Modify system settings (brightness)", {
            startActivity(Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:$packageName")))
        }) { Settings.System.canWrite(this) }
        if (Build.VERSION.SDK_INT >= 31) {
            permRow(p, "On-time reminders (exact alarms)", {
                try {
                    startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:$packageName")))
                } catch (_: Exception) {
                }
            }) { getSystemService(AlarmManager::class.java).canScheduleExactAlarms() }
        }
        val hint = text("If Accessibility or Notification access is greyed out or says “Restricted setting”: tap below, open the ⋮ menu, choose “Allow restricted settings”, then turn it on again.", 12f, Theme.muted)
        hint.setPadding(0, dp(10), 0, dp(6))
        p.addView(hint)
        p.addView(button("Open app info") {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
        })

        val j = section(col, "Diagnostics")
        meterTv = text("Microphone: tap Start, then speak", 14f, Theme.cyan, true)
        heardTv = text("", 13f, Theme.muted)
        j.addView(meterTv)
        j.addView(heardTv)
        testTv = text("", 13f, Theme.ink)
        testTv.setPadding(0, dp(8), 0, dp(8))
        j.addView(button("Test Gemini connection") { geminiTest() }, lp(top = 6))
        j.addView(button("Test screen reading") {
            val pc = PhoneControl.instance
            testTv.text = if (pc == null) "Accessibility is not on." else {
                val r = pc.readScreen()
                "Screen read: ${r.lines().size - 1} elements found. First: " + r.lines().drop(1).take(3).joinToString(" | ")
            }
        }, lp(top = 6))
        j.addView(button("Test contacts & WhatsApp") {
            val c = try { PhoneData(this).contactCount().toString() } catch (e: Exception) { e.message ?: "error" }
            val w = WhatsHub.all().size
            testTv.text = "Contacts found: $c. WhatsApp chats (from notifications): $w. Notification access: ${if (NotifListener.connected) "on" else "OFF"}."
        }, lp(top = 6))
        j.addView(button("What happened (crash / accessibility history)") {
            val h = Diag.read()
            testTv.setTextIsSelectable(true)
            testTv.text = if (h.isBlank()) "No records yet." else h.takeLast(3500)
        }, lp(top = 6))
        j.addView(button("Test app guides") {
            val pm = packageManager
            val guides = AppGuide.list(this).filter { it.name != "General" && it.name != "Blocked apps" }
            val mine = guides.filter { g -> g.pkgs.any { pk -> try { pm.getPackageInfo(pk, 0); true } catch (e: Exception) { false } } }
            testTv.text = "Guide covers ${guides.size} apps. On your phone: ${mine.size} — " + mine.take(25).joinToString(", ") { it.name }
        }, lp(top = 6))
        j.addView(button("Allow background running (battery / autostart)") {
            try {
                startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
                toast("Battery: choose “Unrestricted”. Also turn on Auto-launch if shown.")
            } catch (_: Exception) {
            }
        }, lp(top = 6))
        j.addView(testTv)

        val l = section(col, "Log")
        logTv = text("", 11f, Theme.muted)
        logTv.typeface = Typeface.MONOSPACE
        logTv.setTextIsSelectable(true)
        l.addView(logTv)

        val ab = section(col, "About")
        ab.addView(text("Nova — your personal assistant. Give her a task by voice or text, send a photo, and she completes it while looking at the screen. She asks for confirmation only for delete / switch-off type actions.", 12f, Theme.muted))
        val devFooter = text("Developer Aditya", 11f, Theme.muted)
        devFooter.gravity = Gravity.CENTER_HORIZONTAL
        devFooter.setPadding(0, 0, 0, dp(8))
        col.addView(devFooter, lp(top = 20))
        frame.addView(setScroll)
        pages.add(setScroll)

        // bottom navigation
        val navDivider = View(this)
        navDivider.setBackgroundColor(Theme.line)
        root.addView(navDivider, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(1)))
        val nav = LinearLayout(this)
        nav.setPadding(dp(12), dp(8), dp(12), dp(12))
        nav.setBackgroundColor(Theme.card)
        val labels = listOf("Chat", "Features", "Connectors", "Settings")
        labels.forEachIndexed { idx, label ->
            val b = button(label) { showPage(idx) }
            b.textSize = 12f
            b.minWidth = 0
            b.setSingleLine(true)
            b.ellipsize = TextUtils.TruncateAt.END
            b.minHeight = dp(48)
            b.setPadding(dp(4), dp(6), dp(4), dp(6))
            navBtns.add(b)
            nav.addView(b, weighted(if (idx == 0) 0 else 6))
        }
        root.addView(nav)

        pick("Nova")
        showPage(0)
        return root
    }

    private fun pick(p: String) {
        persona = p
        avatar.persona = p
        Now.persona = p
        irisTab.background = ripple(box(if (p == "Nova") Theme.accent else Color.TRANSPARENT, 11), p == "Nova")
        adamTab.background = ripple(box(if (p == "Adam") Theme.accent else Color.TRANSPARENT, 11), p == "Adam")
        irisTab.setTextColor(if (p == "Nova") Theme.onAccent else Theme.muted)
        adamTab.setTextColor(if (p == "Adam") Theme.onAccent else Theme.muted)
        if (::nameTv.isInitialized) nameTv.text = p
    }

    private fun addBubble(l: EventLog.Line, scrollDown: Boolean = true) {
        if (::emptyState.isInitialized) emptyState.visibility = View.GONE
        if (l.role != "me" && l.role != "sys") {
            val who = if (l.role == "adam") "Adam" else "Nova"
            if (Now.persona != who) avatar.persona = who
        }
        val wrap = LinearLayout(this)
        wrap.orientation = LinearLayout.VERTICAL
        val t = text(
            l.text, if (l.role == "sys") 12f else 15f,
            when (l.role) { "sys" -> Theme.muted; else -> Theme.ink }
        )
        t.setPadding(dp(14), dp(10), dp(14), dp(10))
        t.setLineSpacing(0f, 1.25f)
        t.maxWidth = (resources.displayMetrics.widthPixels * 0.78).toInt()
        t.background = when (l.role) {
            "me" -> box(Theme.bubbleMe, 18, Theme.bubbleMeLine)
            "sys" -> null
            else -> box(Theme.card, 18, Theme.line)
        }
        wrap.addView(t)
        if (l.role != "sys" && l.time > 0) {
            val time = text(java.text.SimpleDateFormat("h:mm a", java.util.Locale.ENGLISH).format(java.util.Date(l.time)), 10f, Theme.muted)
            time.setPadding(dp(6), dp(3), dp(6), 0)
            time.gravity = if (l.role == "me") Gravity.END else Gravity.START
            wrap.addView(time)
        }
        val p = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        p.topMargin = dp(8)
        p.gravity = when (l.role) {
            "me" -> Gravity.END
            "sys" -> Gravity.CENTER_HORIZONTAL
            else -> Gravity.START
        }
        chatBox.addView(wrap, p)
        while (chatBox.childCount > 40) chatBox.removeViewAt(0)
        if (scrollDown) scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }
    }

    private fun withAlpha(c: Int, a: Int) = android.graphics.Color.argb(a, android.graphics.Color.red(c), android.graphics.Color.green(c), android.graphics.Color.blue(c))

    private fun permRow(parent: LinearLayout, name: String, fix: () -> Unit, ok: () -> Boolean) {
        val row = LinearLayout(this)
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPadding(0, dp(4), 0, dp(4))
        val st = text("", 13f, Theme.ink, true)
        st.minWidth = dp(40)
        row.addView(st)
        row.addView(text(name, 14f, Theme.ink), weighted())
        row.addView(button("Open") { fix() })
        parent.addView(row)
        permRows.add(st to ok)
    }

    // ---------------------------------------------------------------- actions

    private fun basePerms(): List<String> {
        val l = mutableListOf(
            Manifest.permission.RECORD_AUDIO, Manifest.permission.READ_CONTACTS, Manifest.permission.WRITE_CONTACTS,
            Manifest.permission.SEND_SMS, Manifest.permission.READ_SMS, Manifest.permission.CALL_PHONE,
            Manifest.permission.ANSWER_PHONE_CALLS, Manifest.permission.READ_CALL_LOG,
            Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR
        )
        if (Build.VERSION.SDK_INT >= 33) {
            l.add(Manifest.permission.POST_NOTIFICATIONS)
            l.add(Manifest.permission.READ_MEDIA_IMAGES)
        } else {
            l.add(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
        return l
    }

    private fun accessibilityOn(): Boolean {
        if (PhoneControl.instance != null) return true
        val s = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
        return s.contains(packageName)
    }

    private fun notifAccessOn(): Boolean {
        val s = Settings.Secure.getString(contentResolver, "enabled_notification_listeners") ?: return false
        return s.contains(packageName)
    }

    private fun refreshPerms() {
        for ((tv, ok) in permRows) {
            val good = try { ok() } catch (e: Exception) { false }
            tv.text = if (good) "OK" else "NO"
            tv.setTextColor(if (good) Theme.good else Theme.bad)
        }
    }

    private fun refreshStart() {
        startBtn.text = if (AssistantService.running) "Stop" else "Start"
    }

    private fun str(k: String) = (fields[k] as? EditText)?.text?.toString().orEmpty()
    private fun bool(k: String) = (fields[k] as? CheckBox)?.isChecked == true
    private fun sel(k: String, def: String) = (fields[k] as? Spinner)?.selectedItem?.toString() ?: def

    private fun save(show: Boolean) {
        prefs.apiKey = str("key")
        prefs.backupKey = str("key2")
        prefs.model = str("model").ifBlank { Prefs.DEFAULT_MODEL }
        prefs.irisVoice = sel("irisVoice", "Leda")
        prefs.adamVoice = sel("adamVoice", "Charon")
        prefs.userName = str("name")
        prefs.search = bool("search")
        prefs.musicApp = sel2("music", "auto")
        prefs.savage = bool("savage")
        prefs.confirmMode = sel2("confirm", "never")
        prefs.micBoost = sel2("boost", "2").toIntOrNull() ?: 2
        prefs.noiseSuppress = bool("ns")
        prefs.lockScreen = bool("lock")
        val wakeChanged = prefs.easyWake != bool("easy")
        prefs.easyWake = bool("easy")
        prefs.halfDuplex = bool("half")
        prefs.announceMsgs = bool("annMsgs")
        prefs.announceGroups = bool("annGroups")
        prefs.announceCalls = bool("annCalls")
        prefs.quietStart = str("qs").ifBlank { "23:00" }
        prefs.quietEnd = str("qe").ifBlank { "07:00" }
        prefs.fastMode = bool("fastMode")
        prefs.screenAlwaysOn = bool("screenAlways")
        prefs.notifTriage = bool("triage")
        prefs.followUp = bool("followUp")
        prefs.batterySaverAuto = bool("batteryAuto")
        prefs.meetingDrivingAuto = bool("meetDrive")
        prefs.busyOn = bool("busy")
        prefs.busyMsg = str("busyMsg")
        prefs.briefTime = str("brief")
        Reminders.scheduleBrief(this)
        if (show) toast(if (wakeChanged && AssistantService.running) "Saved. Tap Stop, then Start to apply the wake word change." else "Saved")
    }

    private fun savePin() {
        val pin = str("pin").trim()
        if (pin.isNotEmpty()) {
            if (pin.length !in 4..16 || !pin.all { it.isDigit() }) {
                toast("PIN must be 4 to 16 digits")
                return
            }
            try {
                Vault.savePin(this, pin)
            } catch (e: Exception) {
                toast("PIN could not be saved: ${e.message}")
                return
            }
            (fields["pin"] as? EditText)?.setText("")
        }
        val code = str("code").trim()
        prefs.codeWord = code
        val want = bool("pinOn")
        if (want && (!Vault.hasPin(this) || code.length < 3)) {
            prefs.pinUnlock = false
            (fields["pinOn"] as? CheckBox)?.isChecked = false
            toast("You need both a PIN and a code word of at least 3 letters")
            return
        }
        prefs.pinUnlock = want
        toast(if (want) "PIN unlock is on. Say: 'Nova, unlock karo, $code'" else "Saved (PIN unlock off)")
    }

    private fun adbHelp() {
        val msg = "Some phones turn Accessibility off to save battery. " +
            "Grant this permission once and Nova will turn it back on herself.\n\n" +
            "From a computer (with USB debugging on):\n${A11y.ADB}\n\n" +
            "Without a computer: turn on Wireless debugging in Developer options, then run the same command with an app like LADB or Shizuku.\n\n" +
            "The command has been copied."
        try {
            val cm = getSystemService(android.content.ClipboardManager::class.java)
            cm.setPrimaryClip(android.content.ClipData.newPlainText("adb", A11y.ADB))
        } catch (_: Exception) {
        }
        android.app.AlertDialog.Builder(this)
            .setTitle("Keep Accessibility on")
            .setMessage(msg)
            .setPositiveButton("OK", null)
            .show()
    }

    /** One connector row: name, capability, honest status, Open button. */
    private fun connectorRow(parent: LinearLayout, name: String, what: String, pkg: String, url: String) {
        val installed = try { packageManager.getPackageInfo(pkg, 0); true } catch (_: Exception) { false }
        val row = LinearLayout(this)
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPadding(0, dp(6), 0, dp(6))
        val texts = LinearLayout(this)
        texts.orientation = LinearLayout.VERTICAL
        texts.addView(text(name, 14f, Theme.ink, true))
        texts.addView(text(what + if (installed) " · App installed" else " · Opens on the web", 12f, Theme.muted))
        row.addView(texts, weighted())
        row.addView(button("Open") {
            val launch = packageManager.getLaunchIntentForPackage(pkg)
            try {
                if (launch != null) startActivity(launch)
                else startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            } catch (_: Exception) {
                toast("Could not open $name")
            }
        })
        parent.addView(row)
    }

    private fun pickPhoto() {
        val i = Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*")
        try {
            startActivityForResult(i, 4200)
        } catch (_: Exception) {
            toast("No photo picker app found")
        }
    }

    private fun clearPendingPhoto() {
        pendingPhoto = null
        if (::attachRow.isInitialized) attachRow.visibility = View.GONE
    }

    /** Decodes a picked photo, downscales to max 1280px JPEG, shows preview. */
    private fun onPhotoPicked(uri: Uri) {
        Thread {
            try {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
                var sample = 1
                while (maxOf(bounds.outWidth, bounds.outHeight) / sample > 1280) sample *= 2
                val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                val bmp = contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
                    ?: throw Exception("photo could not be opened")
                val out = ByteArrayOutputStream()
                bmp.compress(Bitmap.CompressFormat.JPEG, 82, out)
                val jpeg = out.toByteArray()
                ui.post {
                    pendingPhoto = jpeg
                    attachImg.setImageBitmap(bmp)
                    attachRow.visibility = View.VISIBLE
                    toast("Photo attached — tap send")
                }
            } catch (e: Exception) {
                ui.post { toast("Photo could not be attached: ${e.message}") }
            }
        }.start()
    }

    private var pickKind = "img"

    private fun pickMedia(kind: String, type: String) {
        pickKind = kind
        val i = Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(type)
        try {
            startActivityForResult(i, 4100)
        } catch (e: Exception) {
            toast("No file picker app found")
        }
    }

    @Deprecated("Activity result")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        if (requestCode == 4200) {
            onPhotoPicked(uri)
            return
        }
        if (requestCode != 4100) return
        val ok = Avatar.save(this, persona, pickKind, uri)
        avatar.load()
        toast(if (ok) "Avatar updated" else "File could not be copied")
    }

    private fun ready(): Boolean {
        save(false)
        if (prefs.apiKey.isBlank()) {
            toast("Enter your Gemini API key in Settings first")
            return false
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(basePerms().toTypedArray(), 1)
            toast("Please allow microphone permission")
            return false
        }
        return true
    }

    private fun toggleService() {
        if (AssistantService.running) {
            prefs.wantOn = false
            AssistantService.stop(this)
        } else if (ready()) {
            prefs.wantOn = true
            AssistantService.start(this)
        }
        ui.postDelayed({ refreshStart() }, 600)
    }

    private fun talk() {
        if (ready()) {
            prefs.wantOn = true
            AssistantService.talk(this, persona)
        }
        ui.postDelayed({ refreshStart() }, 600)
    }

    private fun sendTyped() {
        val t = input.text.toString().trim()
        val photo = pendingPhoto
        if (t.isEmpty() && photo == null) return
        if (!ready()) return
        input.setText("")
        if (photo != null) {
            clearPendingPhoto()
            try {
                val f = File(cacheDir, "nova_attach_${System.currentTimeMillis()}.jpg")
                f.writeBytes(photo)
                AssistantService.typePhoto(this, persona, t, f.absolutePath)
            } catch (e: Exception) {
                toast("Photo could not be sent: ${e.message}")
            }
        } else {
            AssistantService.type(this, persona, t)
        }
        ui.postDelayed({ refreshStart() }, 600)
    }

    private fun test(p: String) {
        if (!ready()) return
        pick(p)
        AssistantService.type(this, p, "Apna chhota sa intro do, ek dum natural aur pyaar se, do line mein. Phir poochho kya madad karun.")
    }

    private fun appendLog(line: String) {
        val cur = logTv.text.toString()
        val lines = (if (cur.isEmpty()) emptyList() else cur.split("\n")) + line
        logTv.text = lines.takeLast(80).joinToString("\n")
    }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_LONG).show()

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        refreshPerms()
    }
}
