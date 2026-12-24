package com.softcode.irisadam

import android.content.Context

class Prefs(ctx: Context) {
    private val p = ctx.getSharedPreferences("iris", Context.MODE_PRIVATE)

    init {
        // Nova rule: turant karo, confirmation sirf delete/switch off par.
        // One-time migration (marker key) so old installs saved as "smart" also switch;
        // it never runs again, so a value the user picks later in settings is kept.
        // An explicitly chosen "always" is not stomped either: only the old
        // default ("smart", or nothing saved yet) moves to "never".
        if (!p.getBoolean("nova_confirm_migrated", false)) {
            val e = p.edit().putBoolean("nova_confirm_migrated", true)
            val cur = p.getString("confirm_mode", null)
            if (cur == null || cur == "smart") e.putString("confirm_mode", "never")
            e.apply()
        }
    }

    var apiKey: String
        get() = p.getString("api_key", "") ?: ""
        set(v) = p.edit().putString("api_key", v.trim()).apply()

    var model: String
        get() = p.getString("model", DEFAULT_MODEL) ?: DEFAULT_MODEL
        set(v) = p.edit().putString("model", v.trim()).apply()

    var irisVoice: String
        get() = p.getString("iris_voice", "Leda") ?: "Leda"
        set(v) = p.edit().putString("iris_voice", v).apply()

    var adamVoice: String
        get() = p.getString("adam_voice", "Charon") ?: "Charon"
        set(v) = p.edit().putString("adam_voice", v).apply()

    var backupKey: String
        get() = p.getString("backup_key", "") ?: ""
        set(v) = p.edit().putString("backup_key", v.trim()).apply()

    /** Model names, comma separated, tried in order. */
    fun modelList(): List<String> = model.split(",").map { it.trim().removePrefix("models/") }.filter { it.isNotBlank() } + FALLBACK_MODELS

    var userName: String
        get() = p.getString("user_name", "") ?: ""
        set(v) = p.edit().putString("user_name", v.trim()).apply()

    var search: Boolean
        get() = p.getBoolean("search", true)
        set(v) = p.edit().putBoolean("search", v).apply()

    /** Fast mode: slimmer persona, fewer screen re-reads, quicker replies. On by default. */
    var fastMode: Boolean
        get() = p.getBoolean("fast_mode", true)
        set(v) = p.edit().putBoolean("fast_mode", v).apply()

    var easyWake: Boolean
        get() = p.getBoolean("easy_wake", false)
        set(v) = p.edit().putBoolean("easy_wake", v).apply()

    var halfDuplex: Boolean
        get() = p.getBoolean("half_duplex", false)
        set(v) = p.edit().putBoolean("half_duplex", v).apply()

    var announceMsgs: Boolean
        get() = p.getBoolean("ann_msgs", true)
        set(v) = p.edit().putBoolean("ann_msgs", v).apply()

    var announceGroups: Boolean
        get() = p.getBoolean("ann_groups", false)
        set(v) = p.edit().putBoolean("ann_groups", v).apply()

    var announceCalls: Boolean
        get() = p.getBoolean("ann_calls", true)
        set(v) = p.edit().putBoolean("ann_calls", v).apply()

    var quietStart: String
        get() = p.getString("quiet_start", "23:00") ?: "23:00"
        set(v) = p.edit().putString("quiet_start", v.trim()).apply()

    var quietEnd: String
        get() = p.getString("quiet_end", "07:00") ?: "07:00"
        set(v) = p.edit().putString("quiet_end", v.trim()).apply()

    var busyOn: Boolean
        get() = p.getBoolean("busy_on", false)
        set(v) = p.edit().putBoolean("busy_on", v).apply()

    var busyMsg: String
        get() = p.getString("busy_msg", "Abhi busy hoon, thodi der mein baat karta hoon.") ?: ""
        set(v) = p.edit().putString("busy_msg", v.trim()).apply()

    var briefTime: String
        get() = p.getString("brief_time", "") ?: ""
        set(v) = p.edit().putString("brief_time", v.trim()).apply()

    /** never = only delete/edit ask, smart = ask only when Nova wrote the message herself, always = ask every time */
    var confirmMode: String
        get() = p.getString("confirm_mode", "never") ?: "never"
        set(v) = p.edit().putString("confirm_mode", v).apply()

    /** Mic boost: 1 normal, 2 high, 3 very high */
    var micBoost: Int
        get() = p.getInt("mic_boost", 2)
        set(v) = p.edit().putInt("mic_boost", v.coerceIn(1, 3)).apply()

    var noiseSuppress: Boolean
        get() = p.getBoolean("noise_suppress", false)
        set(v) = p.edit().putBoolean("noise_suppress", v).apply()

    /** The user pressed Start (and not Stop): Nova should be listening. */
    var wantOn: Boolean
        get() = p.getBoolean("want_on", false)
        set(v) = p.edit().putBoolean("want_on", v).apply()

    /** Which app plays songs: auto, ytmusic, spotify, jiosaavn, gaana, wynk, amazon. */
    var musicApp: String
        get() = p.getString("music_app", "auto") ?: "auto"
        set(v) = p.edit().putString("music_app", v).apply()

    /** Sharp, cheeky comebacks when someone is rude. */
    var savage: Boolean
        get() = p.getBoolean("savage", false)
        set(v) = p.edit().putBoolean("savage", v).apply()

    var pinUnlock: Boolean
        get() = p.getBoolean("pin_unlock", false)
        set(v) = p.edit().putBoolean("pin_unlock", v).apply()

    /** Word the user must say to allow unlocking with the PIN. */
    var codeWord: String
        get() = p.getString("code_word", "") ?: ""
        set(v) = p.edit().putString("code_word", v.trim().lowercase()).apply()

    /** Screen Reading Always On: verify the screen before/after actions during a task. */
    var screenAlwaysOn: Boolean
        get() = p.getBoolean("screen_always_on", true)
        set(v) = p.edit().putBoolean("screen_always_on", v).apply()

    /** Automation: surface urgent notifications first, summarise the rest. */
    var notifTriage: Boolean
        get() = p.getBoolean("notif_triage", true)
        set(v) = p.edit().putBoolean("notif_triage", v).apply()

    /** Automation: remind about missed calls / unanswered important messages. */
    var followUp: Boolean
        get() = p.getBoolean("follow_up", true)
        set(v) = p.edit().putBoolean("follow_up", v).apply()

    /** Automation: suggest/enable battery saver when battery is low. */
    var batterySaverAuto: Boolean
        get() = p.getBoolean("battery_saver_auto", true)
        set(v) = p.edit().putBoolean("battery_saver_auto", v).apply()

    /** Automation: meeting/driving modes (DND + busy reply) when the user asks or a routine runs. */
    var meetingDrivingAuto: Boolean
        get() = p.getBoolean("meeting_driving_auto", true)
        set(v) = p.edit().putBoolean("meeting_driving_auto", v).apply()

    var lockScreen: Boolean
        get() = p.getBoolean("lock_screen", true)
        set(v) = p.edit().putBoolean("lock_screen", v).apply()

    /** True inside the quiet hours (no message announcements). */
    fun inQuietHours(): Boolean {
        fun mins(s: String): Int? {
            val parts = s.split(":")
            if (parts.size != 2) return null
            val h = parts[0].toIntOrNull() ?: return null
            val m = parts[1].toIntOrNull() ?: return null
            return h * 60 + m
        }
        val a = mins(quietStart) ?: return false
        val b = mins(quietEnd) ?: return false
        val c = java.util.Calendar.getInstance()
        val now = c.get(java.util.Calendar.HOUR_OF_DAY) * 60 + c.get(java.util.Calendar.MINUTE)
        return if (a <= b) now in a until b else now >= a || now < b
    }

    companion object {
        const val DEFAULT_MODEL = "gemini-3.8-live"
        val FALLBACK_MODELS = listOf(
            "gemini-3.8-live",
            "gemini-2.5-flash-native-audio-preview-12-2025",
            "gemini-2.5-flash-native-audio-preview-09-2025"
        )
        val VOICES = listOf(
            "Leda", "Aoede", "Sulafat", "Kore", "Zephyr", "Callirrhoe", "Autonoe", "Despina",
            "Erinome", "Laomedeia", "Achernar", "Gacrux", "Pulcherrima", "Vindemiatrix",
            "Charon", "Orus", "Puck", "Fenrir", "Iapetus", "Enceladus", "Umbriel", "Algieba",
            "Algenib", "Rasalgethi", "Alnilam", "Schedar", "Achird", "Zubenelgenubi",
            "Sadachbia", "Sadaltager"
        )
    }
}
