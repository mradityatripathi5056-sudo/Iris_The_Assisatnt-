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

    private val logListener: (String) -> Unit = { line -> ui.post { appendLog(line) } }
    private val statusListener: (String) -> Unit = { s -> ui.post { statusTv.text = s; refreshStart() } }
    private val chatListener: (EventLog.Line) -> Unit = { l -> ui.post { addBubble(l) } }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        EventLog.init(this)
        @Suppress("DEPRECATION")
        window.statusBarColor = Theme.bg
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
        if (chatBox.childCount == 0) addBubble(EventLog.Line("sys", "'Nova' ya 'Adam' boliye, ya neeche type kariye."), false)
        statusTv.text = EventLog.status
        Diag.takePendingCrash()?.let {
            EventLog.add("Pichhli baar app crash hua tha: $it")
            toast("Pichhli baar app crash hua tha. Jaanch > 'Kya hua tha' mein details hain.")
        }
        if (prefs.wantOn && !accessibilityOn() && A11y.canSelfEnable(this)) {
            Thread { A11y.selfEnable(applicationContext) }.start()
            EventLog.add("Accessibility band thi, wapas on ki")
        }
        // Nova was on before (app update, phone restart, or the phone stopped her): start again
        if (prefs.wantOn && !AssistantService.running && prefs.apiKey.isNotBlank() &&
            checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        ) {
            try {
                AssistantService.start(this)
                EventLog.add("Nova phir se chalu ki")
                ui.postDelayed({ refreshStart() }, 600)
            } catch (e: Exception) {
                EventLog.add("Nova chalu nahi hui: ${e.message}")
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
        b.textSize = 13.5f
        b.typeface = medium
        b.letterSpacing = 0.01f
        b.setTextColor(if (filled) Color.WHITE else Theme.ink)
        b.background = android.graphics.drawable.RippleDrawable(
            ColorStateList.valueOf(Color.argb(40, 255, 255, 255)),
            box(if (filled) Theme.accent else Color.TRANSPARENT, 10, if (filled) null else Theme.line), null
        )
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
        e.backgroundTintList = ColorStateList.valueOf(Theme.line)
        e.inputType = if (secret) InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD else InputType.TYPE_CLASS_TEXT
        fields[key] = e
        return e
    }

    private fun check(key: String, s: String, value: Boolean): CheckBox {
        val c = CheckBox(this)
        c.text = s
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
                meterTv.text = "Mic: " + "|".repeat(bars) + ".".repeat(20 - bars) + if (bars < 3) "  (dheema)" else ""
                heardTv.text = "Wake word ne suna: " + Now.heard.ifBlank { "-" }
            } else {
                meterTv.text = "Mic: Start dabaiye, phir boliye"
            }
            ui.postDelayed(this, 200)
        }
    }

    private fun geminiTest() {
        save(false)
        if (prefs.apiKey.isBlank()) {
            testTv.text = "Pehle API key daaliye."
            return
        }
        testTv.text = "Gemini se jud rahe hain..."
        val t0 = System.currentTimeMillis()
        var g: GeminiLive? = null
        val l = object : GeminiLive.Listener {
            override fun onReady(model: String) {
                val ms = System.currentTimeMillis() - t0
                ui.post { testTv.text = "Gemini juda: $model (${ms} ms). Sab theek." }
                g?.close()
            }
            override fun onAudio(pcm: ByteArray) {}
            override fun onInterrupted() {}
            override fun onTurnComplete() {}
            override fun onInputText(t: String) {}
            override fun onOutputText(t: String) {}
            override fun onToolCall(id: String, name: String, args: org.json.JSONObject) {}
            override fun onSwitched(model: String) {
                ui.post { testTv.text = "Pehla model nahi chala, ab $model try ho raha hai..." }
            }
            override fun onClosed(reason: String, error: Boolean) {
                if (error) ui.post { testTv.text = "Gemini nahi juda: $reason" }
            }
        }
        val gl = GeminiLive(this, listOf(prefs.apiKey, prefs.backupKey), prefs.modelList(), prefs.irisVoice, "Test.", Tools.declarations(), prefs.search, l)
        g = gl
        gl.connect()
        ui.postDelayed({
            if (testTv.text.startsWith("Gemini se jud")) {
                testTv.text = "20 second mein nahi juda. Internet ya API key check kariye."
                gl.close()
            }
        }, 20000)
    }

    private fun label(s: String): TextView {
        val t = text(s, 12.5f, Theme.muted)
        t.setPadding(0, dp(10), 0, dp(2))
        return t
    }

    /** A collapsible card. */
    private fun section(parent: LinearLayout, title: String, open: Boolean = false): LinearLayout {
        val head = text((if (open) "−   " else "+   ") + title, 14.5f, Theme.ink)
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

    private fun build(): View {
        scroll = ScrollView(this)
        scroll.background = Theme.textured(this)
        scroll.isFillViewport = true
        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.setPadding(dp(16), dp(18), dp(16), dp(40))
        scroll.addView(col)

        // header: small portrait on the left, name, status and controls on the right
        val hero = LinearLayout(this)
        hero.gravity = Gravity.CENTER_VERTICAL
        hero.setPadding(dp(12), dp(12), dp(12), dp(12))
        hero.background = box(Theme.card, 16, Theme.line)
        avatar = PortraitView(this, 14f)
        hero.addView(avatar, LinearLayout.LayoutParams(dp(112), dp(140)))
        val side = LinearLayout(this)
        side.orientation = LinearLayout.VERTICAL
        val small = text("PERSONAL ASSISTANT", 10.5f, Theme.muted)
        small.letterSpacing = 0.18f
        side.addView(small)
        nameTv = text("Nova", 26f, Theme.ink)
        nameTv.typeface = Typeface.create("serif", Typeface.NORMAL)
        side.addView(nameTv, lp(top = 2))
        statusTv = text(EventLog.status, 12.5f, Theme.muted)
        statusTv.maxLines = 2
        side.addView(statusTv, lp(top = 2))
        val tabs = LinearLayout(this)
        irisTab = button("Nova") { pick("Nova") }
        adamTab = button("Adam") { pick("Adam") }
        irisTab.minHeight = dp(34); adamTab.minHeight = dp(34)
        irisTab.textSize = 12.5f; adamTab.textSize = 12.5f
        tabs.addView(irisTab, weighted())
        tabs.addView(adamTab, weighted(6))
        side.addView(tabs, lp(top = 8))
        startBtn = button("Start", filled = true) { toggleService() }
        side.addView(startBtn, lp(top = 6))
        hero.addView(side, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f).apply { leftMargin = dp(14) })
        col.addView(hero)
        pick("Nova")

        // chat
        val chatCard = LinearLayout(this)
        chatCard.orientation = LinearLayout.VERTICAL
        chatCard.setPadding(dp(10), dp(10), dp(10), dp(10))
        chatCard.background = box(Theme.card, 16, Theme.line)
        chatBox = LinearLayout(this)
        chatBox.orientation = LinearLayout.VERTICAL
        chatCard.addView(chatBox)
        // attachment preview (photo chosen with +, removed with X, sent with Bhejo)
        attachRow = LinearLayout(this)
        attachRow.gravity = Gravity.CENTER_VERTICAL
        attachRow.visibility = View.GONE
        attachImg = ImageView(this)
        attachImg.scaleType = ImageView.ScaleType.CENTER_CROP
        attachRow.addView(attachImg, LinearLayout.LayoutParams(dp(56), dp(56)))
        attachRow.addView(text("Photo taiyaar hai — sawaal likho ya seedha Bhejo dabao", 12.5f, Theme.muted), weighted(10))
        attachRow.addView(button("X") { clearPendingPhoto() })
        chatCard.addView(attachRow, lp(top = 8))
        val row = LinearLayout(this)
        row.gravity = Gravity.CENTER_VERTICAL
        row.addView(button("+") { pickPhoto() })
        input = EditText(this)
        input.hint = "Nova ko bolo ya likho..."
        input.setTextColor(Theme.ink)
        input.setHintTextColor(Theme.muted)
        input.backgroundTintList = ColorStateList.valueOf(Theme.line)
        input.textSize = 14f
        input.imeOptions = EditorInfo.IME_ACTION_SEND
        input.inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_CAP_SENTENCES
        input.setOnEditorActionListener { _, id, _ ->
            if (id == EditorInfo.IME_ACTION_SEND) { sendTyped(); true } else false
        }
        row.addView(input, weighted(6))
        row.addView(button("Bhejo", filled = true) { sendTyped() }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { leftMargin = dp(6) })
        row.addView(button("Bolo") { talk() }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { leftMargin = dp(6) })
        chatCard.addView(row, lp(top = 6))
        col.addView(chatCard, lp(top = 12))

        // setup
        val s = section(col, "Brain & Voice (API key, aawaz)", prefs.apiKey.isBlank())
        s.addView(label("Gemini API key (aistudio.google.com/apikey)"))
        s.addView(edit("key", "API key", prefs.apiKey, true))
        s.addView(label("Backup API key (limit khatam hone par, optional)"))
        s.addView(edit("key2", "Doosri API key", prefs.backupKey, true))
        s.addView(label("Models (comma se alag, khali = default)"))
        s.addView(edit("model", Prefs.DEFAULT_MODEL, prefs.model))
        s.addView(label("Nova ki aawaz"))
        s.addView(spinner("irisVoice", prefs.irisVoice))
        s.addView(button("Nova ki aawaz suno") { test("Nova") }, lp(top = 4))
        s.addView(label("Adam ki aawaz"))
        s.addView(spinner("adamVoice", prefs.adamVoice))
        s.addView(button("Adam ki aawaz suno") { test("Adam") }, lp(top = 4))
        s.addView(label("Aapko kya bulayein (naam)"))
        s.addView(edit("name", "Jaise: Aditya", prefs.userName))
        s.addView(label("Confirmation (message/call se pehle poochhna)"))
        s.addView(choice("confirm", listOf("Turant karo (sirf delete/switch off par poochho)" to "never", "Sirf jab Nova khud likhe" to "smart", "Har baar poochho" to "always"), prefs.confirmMode))
        s.addView(label("Mic ki sunne ki taakat"))
        s.addView(choice("boost", listOf("High (achha)" to "2", "Bahut high (door se bhi)" to "3", "Normal" to "1"), prefs.micBoost.toString()))
        s.addView(check("ns", "Noise kam karo (shor wali jagah, lekin dheemi aawaz kam sunegi)", prefs.noiseSuppress))
        s.addView(label("Gaane kis app par chalein"))
        s.addView(choice("music", listOf("Apne aap (jo app ho)" to "auto", "YouTube Music" to "ytmusic", "Spotify" to "spotify", "JioSaavn" to "jiosaavn",
            "Gaana" to "gaana", "Wynk" to "wynk", "Amazon Music" to "amazon"), prefs.musicApp))
        s.addView(check("savage", "Savage mode: koi badtameezi ya gaali de to Nova bhi tez jawab de", prefs.savage))
        s.addView(check("lock", "Phone lock ho tab bhi Nova screen par aaye", prefs.lockScreen))
        s.addView(check("search", "Google Search se taaza jaankari", prefs.search))
        s.addView(check("easy", "Aasaan wake word (zyada sensitive)", prefs.easyWake))
        s.addView(check("half", "Echo fix: Nova bole tab mic band", prefs.halfDuplex))
        s.addView(button("Save", filled = true) { save(true) }, lp(top = 8))
        s.addView(button("Purani baatein (chat history) saaf karo") {
            EventLog.clearChat()
            chatBox.removeAllViews()
            toast("History saaf")
        }, lp(top = 6))
        s.addView(button("Model limit record saaf karo") {
            GeminiLive.Health.reset(this)
            toast("Saare models dobara try honge")
        }, lp(top = 6))

        // avatar
        val av = section(col, "Appearance: avatar photo aur video")
        av.addView(text("Nova / Adam ke liye apni pasand ki photo chuniye. Chahein to do chhote video bhi: ek chup rehne ka (idle) " +
            "aur ek bolte hue ka. Nova bolegi tab bolne wala video chalega. Ye upar chune gaye naam (Nova ya Adam) ke liye lagega.", 12.5f, Theme.muted))
        av.addView(button("Photo chuno") { pickMedia("img", "image/*") }, lp(top = 10))
        av.addView(button("Idle video chuno (chup rehte hue)") { pickMedia("idle", "video/*") }, lp(top = 6))
        av.addView(button("Bolte hue ka video chuno") { pickMedia("talk", "video/*") }, lp(top = 6))
        av.addView(button("Avatar hatao (default)") {
            Avatar.clear(this, persona)
            avatar.load()
            toast("Default avatar")
        }, lp(top = 6))

        // announcements
        val a = section(col, "Messages, Calls & Busy Mode")
        a.addView(check("annMsgs", "Naye WhatsApp message bolkar sunao", prefs.announceMsgs))
        a.addView(check("annGroups", "Group ke message bhi sunao", prefs.announceGroups))
        a.addView(check("annCalls", "Aane wali call batao (uthao / kaat do)", prefs.announceCalls))
        a.addView(label("Chup rehne ka time (raat): shuru aur khatam, HH:MM"))
        val q = LinearLayout(this)
        q.addView(edit("qs", "23:00", prefs.quietStart), weighted())
        q.addView(edit("qe", "07:00", prefs.quietEnd), weighted(8))
        a.addView(q)
        a.addView(check("busy", "Busy mode: personal chats ko apne aap ek reply", prefs.busyOn))
        a.addView(label("Busy reply message (end mein 'Nova' ka naam judega)"))
        a.addView(edit("busyMsg", "Abhi busy hoon...", prefs.busyMsg))
        a.addView(label("Subah ka brief kab (HH:MM, khali = band)"))
        a.addView(edit("brief", "07:30", prefs.briefTime))
        a.addView(button("Save", filled = true) { save(true) }, lp(top = 8))

        // connectors
        val cn = section(col, "Connectors (Gmail, GitHub, Spotify...)")
        cn.addView(text(
            "Nova in apps ko kholkar kaam kar sakti hai. Asli account sync (email/calendar data seedha padhna) " +
                "ke liye aapka login/API key lagega — bina uske koi jhootha 'connected' nahi dikhega.",
            12.5f, Theme.muted
        ))
        connectorRow(cn, "Gmail", "Email padhna, likhna, bhejna", "com.google.android.gm", "https://mail.google.com")
        connectorRow(cn, "Google Calendar", "Event, reminder, din ka plan", "com.google.android.calendar", "https://calendar.google.com")
        connectorRow(cn, "Google Drive", "Files aur documents", "com.google.android.apps.docs", "https://drive.google.com")
        connectorRow(cn, "GitHub", "Repo, code, issues", "com.github.android", "https://github.com")
        connectorRow(cn, "Spotify", "Gaane aur playlists", "com.spotify.music", "https://open.spotify.com")
        connectorRow(cn, "WhatsApp", "Message, reply, call", "com.whatsapp", "https://web.whatsapp.com")
        connectorRow(cn, "Telegram", "Chats aur channels", "org.telegram.messenger", "https://web.telegram.org")
        connectorRow(cn, "Notion", "Notes aur pages", "notion.id", "https://www.notion.so")
        connectorRow(cn, "Google Maps", "Rasta aur aas-paas ki jagah", "com.google.android.apps.maps", "https://maps.google.com")

        // automation + screen reading
        val au = section(col, "Automation & Screen Reading", true)
        au.addView(check("screenAlways", "Screen Reading Always On: kaam dekh-dekh kar kare, ho gaya ya nahi khud verify kare", prefs.screenAlwaysOn))
        au.addView(check("triage", "Notification triage: zaroori message pehle, baaki ka summary", prefs.notifTriage))
        au.addView(check("followUp", "Follow-up: missed call / jawab na aaye to khud yaad dilaye", prefs.followUp))
        au.addView(check("batteryAuto", "Battery kam ho to saver mode khud lagaye", prefs.batterySaverAuto))
        au.addView(check("meetDrive", "Meeting/Driving mode: DND + busy reply khud lagaye-hataye", prefs.meetingDrivingAuto))
        au.addView(text(
            "Subah ka brief, busy reply aur quiet hours upar 'Messages, Calls & Busy Mode' mein hain. " +
                "Bank, UPI, OTP aur password wali screen Nova kabhi nahi padhti.",
            12.5f, Theme.muted
        ))
        au.addView(button("Save", filled = true) { save(true) }, lp(top = 8))

        // PIN unlock
        val u = section(col, "Privacy & Safety: PIN se unlock (dhyan se)")
        u.addView(text(
            "Nova aawaz se insaan nahi pehchanti. Isliye ye sirf tab unlock karegi jab aap apna code word bhi bolein " +
                "(jaise: \"Nova, unlock karo, mango\"). PIN yahin type kariye, Nova ko kabhi bolkar mat bataiye. " +
                "PIN phone ke Keystore mein encrypt hokar rehta hai aur kahin bheja nahi jata. Do baar fail hone par ye apne aap ruk jata hai.",
            12.5f, Theme.muted
        ))
        u.addView(check("pinOn", "PIN se unlock on", prefs.pinUnlock))
        u.addView(label(if (Vault.hasPin(this)) "PIN (save hai; badalna ho to naya likhiye)" else "Phone ka PIN"))
        val pinEt = edit("pin", "Sirf number", "", true)
        pinEt.inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
        u.addView(pinEt)
        u.addView(label("Code word (koi aisa shabd jo aam baat mein na aaye)"))
        u.addView(edit("code", "Jaise: mango", prefs.codeWord))
        u.addView(button("Save", filled = true) { savePin() }, lp(top = 8))
        u.addView(button("PIN hatao") {
            Vault.clear(this)
            prefs.pinUnlock = false
            (fields["pinOn"] as? CheckBox)?.isChecked = false
            toast("PIN hata diya")
        }, lp(top = 6))

        // permissions
        val p = section(col, "Permissions (sab OK hone chahiye)", true)
        permRow(p, "Mic, contacts, SMS, call, calendar, photos", {
            val need = basePerms().filter { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }
            if (need.isNotEmpty()) requestPermissions(need.toTypedArray(), 1)
        }) { basePerms().all { checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED } }
        permRow(p, "Phone control (Accessibility)", {
            try {
                startActivity(A11y.settingsIntent(this))
            } catch (e: Exception) {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
            toast("'Nova & Adam phone control' on kariye. 'Restricted setting' likha aaye to App info > 3 dots > Allow restricted settings.")
        }) { accessibilityOn() }
        permRow(p, "Accessibility band ho to Nova khud on kare (optional)", { adbHelp() }) { A11y.canSelfEnable(this) }
        permRow(p, "Notifications padhna (WhatsApp, calls)", {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }) { notifAccessOn() }
        permRow(p, "Battery: background mein chalne do", {
            try {
                startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName")))
            } catch (e: Exception) {
                startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            }
        }) { getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(packageName) }
        permRow(p, "Settings badalna (brightness)", {
            startActivity(Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, Uri.parse("package:$packageName")))
        }) { Settings.System.canWrite(this) }
        if (Build.VERSION.SDK_INT >= 31) {
            permRow(p, "Reminders time par (exact alarm)", {
                try {
                    startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:$packageName")))
                } catch (_: Exception) {
                }
            }) { getSystemService(AlarmManager::class.java).canScheduleExactAlarms() }
        }
        val hint = text(
            "Accessibility ya Notification access grey ho / 'Restricted setting' aaye: neeche button dabaiye, " +
                "upar right ke 3 dots mein 'Allow restricted settings', phir dobara on kariye.", 12.5f, Theme.muted
        )
        hint.setPadding(0, dp(10), 0, dp(6))
        p.addView(hint)
        p.addView(button("App info kholo") {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
        })

        // self test
        val j = section(col, "Diagnostics: jaanch (sab theek chal raha hai?)")
        meterTv = text("Mic: Start dabaiye, phir boliye", 14f, Theme.cyan, true)
        heardTv = text("", 13f, Theme.muted)
        j.addView(meterTv)
        j.addView(heardTv)
        testTv = text("", 13f, Theme.ink)
        testTv.setPadding(0, dp(8), 0, dp(8))
        j.addView(button("Gemini se judne ka test") { geminiTest() }, lp(top = 6))
        j.addView(button("Screen padhne ka test") {
            val pc = PhoneControl.instance
            testTv.text = if (pc == null) "Accessibility on nahi hai." else {
                val r = pc.readScreen()
                "Screen padh li: ${r.lines().size - 1} cheezein mili. Pehli: " + r.lines().drop(1).take(3).joinToString(" | ")
            }
        }, lp(top = 6))
        j.addView(button("Contacts aur WhatsApp test") {
            val c = try { PhoneData(this).contactCount().toString() } catch (e: Exception) { e.message ?: "error" }
            val w = WhatsHub.all().size
            testTv.text = "Contacts mile: $c. WhatsApp chats (notification se): $w. Notification access: ${if (NotifListener.connected) "on" else "OFF"}."
        }, lp(top = 6))
        j.addView(button("Kya hua tha (crash / accessibility history)") {
            val h = Diag.read()
            testTv.setTextIsSelectable(true)
            testTv.text = if (h.isBlank()) "Abhi tak koi record nahi." else h.takeLast(3500)
        }, lp(top = 6))
        j.addView(button("Apps ki guide test") {
            val pm = packageManager
            val guides = AppGuide.list(this).filter { it.name != "General" && it.name != "Blocked apps" }
            val mine = guides.filter { g -> g.pkgs.any { pk -> try { pm.getPackageInfo(pk, 0); true } catch (e: Exception) { false } } }
            testTv.text = "Guide mein ${guides.size} apps. Aapke phone mein inme se ${mine.size}: " + mine.take(25).joinToString(", ") { it.name }
        }, lp(top = 6))
        j.addView(button("Background mein chalne do (battery / autostart)") {
            try {
                startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
                toast("Battery: 'Unrestricted / Allow background activity' chuniye. Auto-launch bhi on kariye.")
            } catch (_: Exception) {
            }
        }, lp(top = 6))
        j.addView(testTv)

        // log
        val l = section(col, "Log (kya hua)")
        logTv = text("", 11.5f, Theme.muted)
        logTv.typeface = Typeface.MONOSPACE
        logTv.setTextIsSelectable(true)
        l.addView(logTv)

        // about
        val ab = section(col, "About Nova")
        ab.addView(text(
            "Nova — aapki personal assistant. Bolkar ya likhkar kaam do, photo bhejo, " +
                "screen dekh-dekh kar kaam pura karegi. Confirmation sirf delete/switch off jaise kaam par.",
            12.5f, Theme.muted
        ))
        ab.addView(text("Developer Aditya", 11f, Theme.muted), lp(top = 10))
        val footer = text("Developer Aditya", 10.5f, Theme.muted)
        footer.gravity = Gravity.CENTER_HORIZONTAL
        col.addView(footer, lp(top = 18))
        return scroll
    }

    private fun pick(p: String) {
        persona = p
        avatar.persona = p
        Now.persona = p
        irisTab.background = box(if (p == "Nova") Theme.card2 else Color.TRANSPARENT, 10, if (p == "Nova") Theme.iris else Theme.line)
        adamTab.background = box(if (p == "Adam") Theme.card2 else Color.TRANSPARENT, 10, if (p == "Adam") Theme.adam else Theme.line)
        irisTab.setTextColor(if (p == "Nova") Theme.ink else Theme.muted)
        adamTab.setTextColor(if (p == "Adam") Theme.ink else Theme.muted)
        if (::nameTv.isInitialized) nameTv.text = p
    }

    private fun addBubble(l: EventLog.Line, scrollDown: Boolean = true) {
        if (l.role != "me" && l.role != "sys") {
            val who = if (l.role == "adam") "Adam" else "Nova"
            if (Now.persona != who) avatar.persona = who
        }
        val t = text(
            l.text, if (l.role == "sys") 12f else 14.5f,
            when (l.role) { "sys" -> Theme.muted; "me" -> Color.WHITE; else -> Theme.ink }
        )
        t.setPadding(dp(14), dp(10), dp(14), dp(10))
        t.setLineSpacing(0f, 1.2f)
        t.maxWidth = (resources.displayMetrics.widthPixels * 0.78).toInt()
        t.background = when (l.role) {
            "me" -> box(Theme.accent, 18)
            "sys" -> null
            else -> box(Theme.card2, 18, withAlpha(if (l.role == "adam") Theme.adam else Theme.iris, 90))
        }
        val p = LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        p.topMargin = dp(6)
        p.gravity = when (l.role) {
            "me" -> Gravity.END
            "sys" -> Gravity.CENTER_HORIZONTAL
            else -> Gravity.START
        }
        chatBox.addView(t, p)
        while (chatBox.childCount > 40) chatBox.removeViewAt(0)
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
        row.addView(button("Kholo") { fix() })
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
        startBtn.text = if (AssistantService.running) "Stop (sunna band karo)" else "Start (hamesha suno)"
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
        prefs.screenAlwaysOn = bool("screenAlways")
        prefs.notifTriage = bool("triage")
        prefs.followUp = bool("followUp")
        prefs.batterySaverAuto = bool("batteryAuto")
        prefs.meetingDrivingAuto = bool("meetDrive")
        prefs.busyOn = bool("busy")
        prefs.busyMsg = str("busyMsg")
        prefs.briefTime = str("brief")
        Reminders.scheduleBrief(this)
        if (show) toast(if (wakeChanged && AssistantService.running) "Save ho gaya. Wake word ke liye Stop karke Start kariye." else "Save ho gaya")
    }

    private fun savePin() {
        val pin = str("pin").trim()
        if (pin.isNotEmpty()) {
            if (pin.length !in 4..16 || !pin.all { it.isDigit() }) {
                toast("PIN 4 se 16 number ka hona chahiye")
                return
            }
            try {
                Vault.savePin(this, pin)
            } catch (e: Exception) {
                toast("PIN save nahi hua: ${e.message}")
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
            toast("PIN aur kam se kam 3 akshar ka code word dono chahiye")
            return
        }
        prefs.pinUnlock = want
        toast(if (want) "PIN unlock on. Boliye: 'Nova, unlock karo, $code'" else "Save ho gaya (PIN unlock band)")
    }

    private fun adbHelp() {
        val msg = "Kuch phones battery bachane ke liye Accessibility apne aap band kar dete hain. " +
            "Ek baar ye permission de do, phir Nova use khud wapas on kar degi.\n\n" +
            "Computer se (USB debugging on karke):\n${A11y.ADB}\n\n" +
            "Bina computer: Developer options mein Wireless debugging on kariye, phir LADB ya Shizuku jaisa app use karke yahi command chalaiye.\n\n" +
            "Command copy ho gayi hai."
        try {
            val cm = getSystemService(android.content.ClipboardManager::class.java)
            cm.setPrimaryClip(android.content.ClipData.newPlainText("adb", A11y.ADB))
        } catch (_: Exception) {
        }
        android.app.AlertDialog.Builder(this)
            .setTitle("Accessibility khud on ho")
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
        texts.addView(text(name, 14.5f, Theme.ink, true))
        texts.addView(text(what + if (installed) " · app installed" else " · web khulega", 12f, Theme.muted))
        row.addView(texts, weighted())
        row.addView(button("Kholo") {
            val launch = packageManager.getLaunchIntentForPackage(pkg)
            try {
                if (launch != null) startActivity(launch)
                else startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            } catch (_: Exception) {
                toast("$name khul nahi paya")
            }
        })
        parent.addView(row)
    }

    private fun pickPhoto() {
        val i = Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("image/*")
        try {
            startActivityForResult(i, 4200)
        } catch (_: Exception) {
            toast("Photo chunne wala app nahi mila")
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
                    ?: throw Exception("photo nahi khuli")
                val out = ByteArrayOutputStream()
                bmp.compress(Bitmap.CompressFormat.JPEG, 82, out)
                val jpeg = out.toByteArray()
                ui.post {
                    pendingPhoto = jpeg
                    attachImg.setImageBitmap(bmp)
                    attachRow.visibility = View.VISIBLE
                    toast("Photo lag gayi, ab Bhejo dabao")
                }
            } catch (e: Exception) {
                ui.post { toast("Photo nahi lagi: ${e.message}") }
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
            toast("File chunne wala app nahi mila")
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
        toast(if (ok) "Avatar set ho gaya" else "File copy nahi hui")
    }

    private fun ready(): Boolean {
        save(false)
        if (prefs.apiKey.isBlank()) {
            toast("Pehle Setup mein Gemini API key daaliye")
            return false
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(basePerms().toTypedArray(), 1)
            toast("Mic ki permission dijiye")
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
                toast("Photo bhejna fail: ${e.message}")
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
