package com.softcode.irisadam

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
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
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast

/** Setup screen: API key, voices, permissions, start/stop, and a live log. */
class MainActivity : Activity() {

    private lateinit var prefs: Prefs
    private lateinit var statusTv: TextView
    private lateinit var startBtn: Button
    private lateinit var logTv: TextView
    private lateinit var keyEt: EditText
    private lateinit var modelEt: EditText
    private lateinit var nameEt: EditText
    private lateinit var irisSp: Spinner
    private lateinit var adamSp: Spinner
    private lateinit var searchCb: CheckBox
    private lateinit var easyCb: CheckBox
    private lateinit var halfCb: CheckBox
    private val permRows = ArrayList<Pair<TextView, () -> Boolean>>()
    private val ui = Handler(Looper.getMainLooper())

    private val bg = Color.parseColor("#101418")
    private val card = Color.parseColor("#1A2027")
    private val ink = Color.parseColor("#ECE9E2")
    private val muted = Color.parseColor("#9AA3AD")
    private val gold = Color.parseColor("#E0A93B")
    private val green = Color.parseColor("#5CC48A")
    private val red = Color.parseColor("#E57368")

    private val logListener: (String) -> Unit = { line -> ui.post { appendLog(line) } }
    private val statusListener: (String) -> Unit = { s -> ui.post { statusTv.text = s; refreshStart() } }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        prefs = Prefs(this)
        window.statusBarColor = bg
        setContentView(build())
    }

    override fun onResume() {
        super.onResume()
        EventLog.listen(logListener)
        EventLog.listenStatus(statusListener)
        logTv.text = EventLog.all().takeLast(80).joinToString("\n")
        statusTv.text = EventLog.status
        refreshPerms()
        refreshStart()
    }

    override fun onPause() {
        EventLog.unlisten(logListener)
        EventLog.unlistenStatus(statusListener)
        super.onPause()
    }

    // ---------------------------------------------------------------- layout

    private fun build(): View {
        val sv = ScrollView(this)
        sv.setBackgroundColor(bg)
        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.setPadding(dp(18), dp(22), dp(18), dp(40))
        sv.addView(col)

        col.addView(text("Iris & Adam", 28f, ink, true))
        col.addView(text("'Iris' bolo to ladki ki aawaz, 'Adam' bolo to ladke ki. Naam baat mein kahin bhi aa sakta hai.", 14f, muted, false))

        statusTv = text(EventLog.status, 18f, gold, true)
        statusTv.setPadding(0, dp(16), 0, dp(10))
        col.addView(statusTv)

        startBtn = button("Start") { toggleService() }
        col.addView(startBtn)
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.addView(button("Iris se baat") { talk("Iris") }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(space(dp(10)))
        row.addView(button("Adam se baat") { talk("Adam") }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        col.addView(row)

        // setup
        val s = section(col, "1. Setup")
        keyEt = edit("Gemini API key (aistudio.google.com/apikey)", prefs.apiKey, true)
        s.addView(keyEt)
        modelEt = edit("Model", prefs.model, false)
        s.addView(label("Model (khali chhodo to default)"))
        s.addView(modelEt)
        s.addView(label("Iris ki aawaz"))
        irisSp = spinner(prefs.irisVoice)
        s.addView(irisSp)
        s.addView(label("Adam ki aawaz"))
        adamSp = spinner(prefs.adamVoice)
        s.addView(adamSp)
        s.addView(label("Aapko kya bulayein (jaise Sir, Bhaiya, ya naam)"))
        nameEt = edit("Jaise: Aditya", prefs.userName, false)
        s.addView(nameEt)
        searchCb = check("Google Search se taaza jaankari", prefs.search)
        easyCb = check("Aasaan wake word (zyada sensitive, galti se bhi jaag sakta hai)", prefs.easyWake)
        halfCb = check("Echo fix: jab Iris bole tab mic band (agar wo khud ko sunke ruk jaati hai)", prefs.halfDuplex)
        s.addView(searchCb)
        s.addView(easyCb)
        s.addView(halfCb)
        s.addView(button("Save") { save() })

        // permissions
        val p = section(col, "2. Permissions (sab green hone chahiye)")
        permRow(p, "Mic, contacts, SMS, call, notification", {
            val need = basePerms().filter { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }
            if (need.isNotEmpty()) requestPermissions(need.toTypedArray(), 1)
        }) { basePerms().all { checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED } }
        permRow(p, "Phone control (Accessibility)", {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            toast("Installed apps / Downloaded apps mein 'Iris & Adam phone control' on kariye")
        }) { accessibilityOn() }
        permRow(p, "Notifications padhna", {
            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }) { notifAccessOn() }
        permRow(p, "Battery: background mein chalne do", {
            try {
                startActivity(Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName")))
            } catch (e: Exception) {
                startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            }
        }) { getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(packageName) }
        val hint = text(
            "Accessibility grey ho ya 'Restricted setting' aaye: neeche wala button dabaiye, upar right ke 3 dots mein " +
                "'Allow restricted settings' chuniye, phir Accessibility dobara on kariye.", 13f, muted, false
        )
        hint.setPadding(0, dp(10), 0, dp(6))
        p.addView(hint)
        p.addView(button("App info kholo (restricted settings)") {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
        })

        // log
        val l = section(col, "3. Kya hua (log)")
        logTv = text("", 12f, muted, false)
        logTv.typeface = Typeface.MONOSPACE
        logTv.setTextIsSelectable(true)
        l.addView(logTv)
        return sv
    }

    private fun section(parent: LinearLayout, title: String): LinearLayout {
        val t = text(title, 17f, ink, true)
        t.setPadding(0, dp(26), 0, dp(8))
        parent.addView(t)
        val box = LinearLayout(this)
        box.orientation = LinearLayout.VERTICAL
        box.setPadding(dp(14), dp(12), dp(14), dp(14))
        box.background = GradientDrawable().apply { setColor(card); cornerRadius = dp(8).toFloat() }
        parent.addView(box)
        return box
    }

    private fun text(s: String, size: Float, color: Int, bold: Boolean): TextView {
        val t = TextView(this)
        t.text = s
        t.textSize = size
        t.setTextColor(color)
        if (bold) t.setTypeface(t.typeface, Typeface.BOLD)
        return t
    }

    private fun label(s: String): TextView {
        val t = text(s, 13f, muted, false)
        t.setPadding(0, dp(10), 0, dp(2))
        return t
    }

    private fun edit(hint: String, value: String, secret: Boolean): EditText {
        val e = EditText(this)
        e.hint = hint
        e.setText(value)
        e.setTextColor(ink)
        e.setHintTextColor(muted)
        e.setSingleLine(true)
        e.inputType = if (secret) InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD else InputType.TYPE_CLASS_TEXT
        return e
    }

    private fun spinner(selected: String): Spinner {
        val sp = Spinner(this)
        sp.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, Prefs.VOICES)
        val i = Prefs.VOICES.indexOf(selected)
        if (i >= 0) sp.setSelection(i)
        return sp
    }

    private fun check(s: String, value: Boolean): CheckBox {
        val c = CheckBox(this)
        c.text = s
        c.setTextColor(ink)
        c.isChecked = value
        return c
    }

    private fun button(s: String, onClick: () -> Unit): Button {
        val b = Button(this)
        b.text = s
        b.setAllCaps(false)
        b.setOnClickListener { onClick() }
        return b
    }

    private fun space(w: Int): View {
        val v = View(this)
        v.layoutParams = LinearLayout.LayoutParams(w, 1)
        return v
    }

    private fun permRow(parent: LinearLayout, name: String, fix: () -> Unit, ok: () -> Boolean) {
        val row = LinearLayout(this)
        row.orientation = LinearLayout.HORIZONTAL
        row.gravity = Gravity.CENTER_VERTICAL
        row.setPadding(0, dp(6), 0, dp(6))
        val st = text("", 14f, ink, true)
        st.minWidth = dp(44)
        val nm = text(name, 14f, ink, false)
        row.addView(st)
        row.addView(nm, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        row.addView(button("Kholo") { fix() })
        parent.addView(row)
        permRows.add(st to ok)
    }

    // ---------------------------------------------------------------- actions

    private fun basePerms(): List<String> {
        val l = mutableListOf(
            Manifest.permission.RECORD_AUDIO, Manifest.permission.READ_CONTACTS,
            Manifest.permission.SEND_SMS, Manifest.permission.CALL_PHONE
        )
        if (Build.VERSION.SDK_INT >= 33) l.add(Manifest.permission.POST_NOTIFICATIONS)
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
            tv.setTextColor(if (good) green else red)
        }
    }

    private fun refreshStart() {
        startBtn.text = if (AssistantService.running) "Stop (sunna band karo)" else "Start (hamesha suno)"
    }

    private fun save() {
        prefs.apiKey = keyEt.text.toString()
        prefs.model = modelEt.text.toString().ifBlank { Prefs.DEFAULT_MODEL }
        prefs.irisVoice = irisSp.selectedItem?.toString() ?: "Sulafat"
        prefs.adamVoice = adamSp.selectedItem?.toString() ?: "Charon"
        prefs.userName = nameEt.text.toString()
        prefs.search = searchCb.isChecked
        val wakeChanged = prefs.easyWake != easyCb.isChecked
        prefs.easyWake = easyCb.isChecked
        prefs.halfDuplex = halfCb.isChecked
        toast(if (wakeChanged && AssistantService.running) "Save ho gaya. Wake word badalne ke liye Stop karke Start kariye." else "Save ho gaya")
    }

    private fun ready(): Boolean {
        save()
        if (prefs.apiKey.isBlank()) {
            toast("Pehle Gemini API key daaliye")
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
            AssistantService.stop(this)
        } else if (ready()) {
            AssistantService.start(this)
        }
        ui.postDelayed({ refreshStart() }, 600)
    }

    private fun talk(p: String) {
        if (ready()) AssistantService.talk(this, p)
        ui.postDelayed({ refreshStart() }, 600)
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
