package com.softcode.irisadam

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.MediaRecorder
import android.media.ToneGenerator
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.NoiseSuppressor
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.SystemClock
import org.json.JSONObject
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.Executors

/**
 * Always-on part of the app: listens for "Iris" / "Adam", then talks with Gemini Live
 * until the conversation ends, then goes back to listening.
 */
class AssistantService : Service() {

    companion object {
        const val ACTION_START = "com.softcode.irisadam.START"
        const val ACTION_STOP = "com.softcode.irisadam.STOP"
        const val ACTION_TALK = "com.softcode.irisadam.TALK"
        const val EXTRA_PERSONA = "persona"
        private const val CHANNEL = "iris_listen"
        private const val NOTIF_ID = 7

        @Volatile
        var running = false

        fun start(ctx: Context) {
            ctx.startForegroundService(Intent(ctx, AssistantService::class.java).setAction(ACTION_START))
        }

        fun stop(ctx: Context) {
            ctx.startService(Intent(ctx, AssistantService::class.java).setAction(ACTION_STOP))
        }

        fun talk(ctx: Context, persona: String) {
            ctx.startForegroundService(
                Intent(ctx, AssistantService::class.java).setAction(ACTION_TALK).putExtra(EXTRA_PERSONA, persona)
            )
        }
    }

    private enum class Mode { WAKE, CONNECTING, LIVE }

    @Volatile private var mode = Mode.WAKE
    @Volatile private var micOn = false
    private var micThread: Thread? = null
    @Volatile private var wake: WakeWord? = null
    @Volatile private var live: GeminiLive? = null
    @Volatile private var out: AudioOut? = null
    @Volatile private var tools: ToolRunner? = null
    @Volatile private var persona = "Iris"
    @Volatile private var lastActivity = 0L
    private val ring = RingBuffer(16000 * 2 * 3)
    private val lock = Any()
    private val exec = Executors.newSingleThreadExecutor()
    private val heard = CopyOnWriteArrayList<Pair<Long, String>>()
    private val userLine = StringBuilder()
    private val botLine = StringBuilder()
    private val main = Handler(Looper.getMainLooper())
    private lateinit var prefs: Prefs
    private var aec: AcousticEchoCanceler? = null
    private var ns: NoiseSuppressor? = null
    private var savedAudioMode = AudioManager.MODE_NORMAL
    private var wakeLock: PowerManager.WakeLock? = null
    private var fgStarted = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        prefs = Prefs(this)
        running = true
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            shutdown()
            stopSelf()
            return START_NOT_STICKY
        }
        if (!fgStarted) {
            if (!startFg()) {
                stopSelf()
                return START_NOT_STICKY
            }
            fgStarted = true
        }
        if (!micOn) startMic()
        if (intent?.action == ACTION_TALK) {
            val p = intent.getStringExtra(EXTRA_PERSONA) ?: "Iris"
            trigger(p, null)
        }
        return START_STICKY
    }

    override fun onDestroy() {
        shutdown()
        running = false
        EventLog.setStatus("Band hai")
        super.onDestroy()
    }

    // ---------------------------------------------------------------- notification

    private fun notif(text: String): Notification {
        val nm = getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(CHANNEL) == null) {
            nm.createNotificationChannel(NotificationChannel(CHANNEL, "Iris sun rahi hai", NotificationManager.IMPORTANCE_LOW))
        }
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        val stop = PendingIntent.getService(
            this, 1, Intent(this, AssistantService::class.java).setAction(ACTION_STOP), PendingIntent.FLAG_IMMUTABLE
        )
        val iris = PendingIntent.getService(
            this, 2, Intent(this, AssistantService::class.java).setAction(ACTION_TALK).putExtra(EXTRA_PERSONA, "Iris"),
            PendingIntent.FLAG_IMMUTABLE
        )
        return Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_notif)
            .setContentTitle("Iris & Adam")
            .setContentText(text)
            .setContentIntent(open)
            .setOngoing(true)
            .addAction(Notification.Action.Builder(null, "Iris se baat", iris).build())
            .addAction(Notification.Action.Builder(null, "Band karo", stop).build())
            .build()
    }

    private fun startFg(): Boolean = try {
        val n = notif("'Iris' ya 'Adam' boliye")
        if (Build.VERSION.SDK_INT >= 30) {
            startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
        } else {
            startForeground(NOTIF_ID, n)
        }
        true
    } catch (e: Exception) {
        EventLog.add("Service start nahi hua: ${e.message}. App kholke Start dabaiye.")
        false
    }

    private fun status(text: String) {
        EventLog.setStatus(text)
        try {
            getSystemService(NotificationManager::class.java).notify(NOTIF_ID, notif(text))
        } catch (_: Exception) {
        }
    }

    // ---------------------------------------------------------------- microphone

    @SuppressLint("MissingPermission")
    private fun startMic() {
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            EventLog.add("Mic permission nahi hai")
            status("Mic permission chahiye")
            return
        }
        val min = AudioRecord.getMinBufferSize(16000, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        val rec = try {
            AudioRecord(
                MediaRecorder.AudioSource.VOICE_COMMUNICATION, 16000,
                AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, maxOf(min, 6400) * 2
            )
        } catch (e: Exception) {
            EventLog.add("Mic nahi khula: ${e.message}")
            return
        }
        if (rec.state != AudioRecord.STATE_INITIALIZED) {
            EventLog.add("Mic nahi khula (koi aur app use kar raha hai?)")
            rec.release()
            return
        }
        try {
            if (AcousticEchoCanceler.isAvailable()) aec = AcousticEchoCanceler.create(rec.audioSessionId)?.also { it.enabled = true }
            if (NoiseSuppressor.isAvailable()) ns = NoiseSuppressor.create(rec.audioSessionId)?.also { it.enabled = true }
        } catch (_: Exception) {
        }
        try {
            wakeLock = getSystemService(PowerManager::class.java)
                .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "iris:listen").also { it.acquire() }
        } catch (_: Exception) {
        }
        micOn = true
        micThread = Thread({ micLoop(rec) }, "iris-mic").apply { start() }
    }

    private fun micLoop(rec: AudioRecord) {
        try {
            rec.startRecording()
            if (wake == null) {
                status("Wake word load ho raha hai...")
                val w = WakeWord(this, prefs.easyWake)
                val ok = try { w.load() } catch (e: Exception) {
                    EventLog.add("Wake word error: ${e.message}")
                    false
                }
                if (ok) {
                    wake = w
                    EventLog.add("Taiyaar. 'Iris' ya 'Adam' boliye.")
                } else {
                    EventLog.add("Wake word nahi chala. App se 'Iris se baat' button use kariye.")
                }
                if (mode == Mode.WAKE) status("'Iris' ya 'Adam' boliye")
            }
            val buf = ByteArray(3200) // 100 ms
            while (micOn) {
                val n = rec.read(buf, 0, buf.size)
                if (n <= 0) continue
                ring.write(buf, n)
                when (mode) {
                    Mode.WAKE -> {
                        val hit = wake?.feed(buf, n)
                        if (hit != null) {
                            EventLog.add("Wake: $hit")
                            trigger(hit, ring.last(16000 * 2 * 2))
                        }
                    }
                    Mode.CONNECTING, Mode.LIVE -> {
                        val g = live ?: continue
                        val o = out
                        if (prefs.halfDuplex && o != null && o.isSpeaking()) {
                            g.sendAudio(ByteArray(n), n)
                        } else {
                            g.sendAudio(buf, n)
                        }
                    }
                }
            }
        } catch (e: Exception) {
            EventLog.add("Mic error: ${e.message}")
        } finally {
            try {
                rec.stop()
            } catch (_: Exception) {
            }
            rec.release()
        }
    }

    // ---------------------------------------------------------------- conversation

    private fun trigger(p: String, pre: ByteArray?) {
        synchronized(lock) {
            if (live != null) return
            val key = prefs.apiKey
            if (key.isBlank()) {
                EventLog.add("Pehle app mein Gemini API key daaliye")
                return
            }
            persona = p
            mode = Mode.CONNECTING
            lastActivity = SystemClock.elapsedRealtime()
            heard.clear()
            chime()
            enterCallAudio()
            out = AudioOut()
            tools = ToolRunner(this, { since -> saidYesSince(since) }, { img -> live?.sendImage(img) })
            val voice = if (p == "Adam") prefs.adamVoice else prefs.irisVoice
            val models = listOf(prefs.model) + Prefs.FALLBACK_MODELS
            val g = GeminiLive(key, models, voice, Persona.system(p, prefs), Tools.declarations(), prefs.search, listener)
            live = g
            if (pre != null && pre.isNotEmpty()) g.sendAudio(pre, pre.size)
            g.connect()
            status("$p jud rahi hai...".replace("Adam jud rahi", "Adam jud raha"))
        }
        main.removeCallbacks(watchdog)
        main.postDelayed(watchdog, 1000)
    }

    private val listener = object : GeminiLive.Listener {
        override fun onReady(model: String) {
            mode = Mode.LIVE
            lastActivity = SystemClock.elapsedRealtime()
            EventLog.add("Gemini juda: $model")
            status(if (persona == "Adam") "Adam sun raha hai..." else "Iris sun rahi hai...")
        }

        override fun onAudio(pcm: ByteArray) {
            out?.play(pcm)
            lastActivity = SystemClock.elapsedRealtime()
        }

        override fun onInterrupted() {
            out?.interrupt()
        }

        override fun onTurnComplete() {
            lastActivity = SystemClock.elapsedRealtime()
            flushLines()
        }

        override fun onInputText(t: String) {
            heard.add(SystemClock.elapsedRealtime() to t)
            synchronized(userLine) { userLine.append(t) }
            lastActivity = SystemClock.elapsedRealtime()
        }

        override fun onOutputText(t: String) {
            synchronized(userLine) {
                if (userLine.isNotBlank()) {
                    EventLog.add("Aap: " + userLine.toString().trim())
                    userLine.setLength(0)
                }
            }
            synchronized(botLine) { botLine.append(t) }
        }

        override fun onToolCall(id: String, name: String, args: JSONObject) {
            flushLines()
            EventLog.add("Kaam: $name $args")
            lastActivity = SystemClock.elapsedRealtime()
            exec.execute {
                val r = tools?.run(name, args) ?: JSONObject().put("result", "Session band ho gaya")
                EventLog.add("Result: " + r.optString("result").take(160).replace('\n', ' '))
                live?.sendToolResponse(id, name, r)
                lastActivity = SystemClock.elapsedRealtime()
                if (name == "end_conversation") {
                    SystemClock.sleep(1500)
                    val end = SystemClock.elapsedRealtime() + 8000
                    while (out?.isSpeaking() == true && SystemClock.elapsedRealtime() < end) SystemClock.sleep(200)
                    main.post { endSession("bye") }
                }
            }
        }

        override fun onClosed(reason: String, error: Boolean) {
            if (error) EventLog.add("Connection band: $reason")
            main.post { endSession(if (error) "error" else "closed") }
        }
    }

    private fun flushLines() {
        synchronized(userLine) {
            if (userLine.isNotBlank()) EventLog.add("Aap: " + userLine.toString().trim())
            userLine.setLength(0)
        }
        synchronized(botLine) {
            if (botLine.isNotBlank()) EventLog.add("$persona: " + botLine.toString().trim())
            botLine.setLength(0)
        }
    }

    /** Did the user clearly say yes after this moment? Used before sending messages or calling. */
    private fun saidYesSince(since: Long): Boolean {
        val text = heard.filter { it.first >= since }.joinToString(" ") { it.second }.lowercase()
        if (text.isBlank()) return false
        val no = listOf("nahi", "nahin", "mat ", "cancel", "ruk", "no ", "नहीं", "मत", "रुको")
        if (no.any { text.contains(it) } || text.trim() == "no") return false
        val yes = listOf(
            "haan", "han", "haa", "ha ", "yes", "yeah", "yup", "ok", "okay", "theek", "thik", "bhej", "kar do",
            "karo", "sure", "done", "chalo", "laga", "हाँ", "हां", "हा", "भेज", "ठीक", "कर दो", "करो", "लगा"
        )
        return yes.any { text.contains(it) } || text.trim() == "ha"
    }

    private val watchdog = object : Runnable {
        override fun run() {
            if (live == null) return
            val idle = SystemClock.elapsedRealtime() - lastActivity
            val speaking = out?.isSpeaking() == true
            if (!speaking && idle > 30_000) {
                EventLog.add("30 sec chup, wapas wake word par")
                endSession("idle")
                return
            }
            if (mode == Mode.CONNECTING && idle > 15_000) {
                EventLog.add("Gemini se judne mein der, band kar rahe hain")
                endSession("timeout")
                return
            }
            main.postDelayed(this, 1000)
        }
    }

    private fun endSession(reason: String) {
        synchronized(lock) {
            if (live == null && mode == Mode.WAKE) return
            flushLines()
            live?.close()
            live = null
            out?.release()
            out = null
            tools = null
            exitCallAudio()
            wake?.reset()
            ring.clear()
            mode = Mode.WAKE
        }
        main.removeCallbacks(watchdog)
        if (micOn) status("'Iris' ya 'Adam' boliye")
        if (reason != "bye") EventLog.add("Baat khatam ($reason)")
    }

    // ---------------------------------------------------------------- audio routing

    private fun enterCallAudio() {
        try {
            val am = getSystemService(AudioManager::class.java)
            savedAudioMode = am.mode
            am.mode = AudioManager.MODE_IN_COMMUNICATION
            if (Build.VERSION.SDK_INT >= 31) {
                val devices = am.availableCommunicationDevices
                val order = listOf(
                    AudioDeviceInfo.TYPE_BLUETOOTH_SCO, AudioDeviceInfo.TYPE_BLE_HEADSET,
                    AudioDeviceInfo.TYPE_WIRED_HEADSET, AudioDeviceInfo.TYPE_USB_HEADSET,
                    AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
                )
                val pick = order.firstNotNullOfOrNull { t -> devices.firstOrNull { it.type == t } }
                if (pick != null) am.setCommunicationDevice(pick)
            } else {
                @Suppress("DEPRECATION")
                am.isSpeakerphoneOn = !am.isWiredHeadsetOn && !am.isBluetoothScoOn
            }
        } catch (_: Exception) {
        }
    }

    private fun exitCallAudio() {
        try {
            val am = getSystemService(AudioManager::class.java)
            if (Build.VERSION.SDK_INT >= 31) {
                am.clearCommunicationDevice()
            } else {
                @Suppress("DEPRECATION")
                am.isSpeakerphoneOn = false
            }
            am.mode = if (savedAudioMode == AudioManager.MODE_IN_COMMUNICATION) AudioManager.MODE_NORMAL else savedAudioMode
        } catch (_: Exception) {
        }
    }

    private fun chime() {
        try {
            val tg = ToneGenerator(AudioManager.STREAM_MUSIC, 70)
            tg.startTone(ToneGenerator.TONE_PROP_BEEP2, 160)
            main.postDelayed({ tg.release() }, 400)
        } catch (_: Exception) {
        }
    }

    private fun shutdown() {
        endSession("stop")
        micOn = false
        try {
            micThread?.join(800)
        } catch (_: Exception) {
        }
        micThread = null
        try {
            aec?.release()
            ns?.release()
        } catch (_: Exception) {
        }
        aec = null
        ns = null
        wake?.close()
        wake = null
        try {
            wakeLock?.let { if (it.isHeld) it.release() }
        } catch (_: Exception) {
        }
        wakeLock = null
        EventLog.setStatus("Band hai")
    }
}
