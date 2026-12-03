package com.softcode.irisadam

import android.content.Context

class Prefs(ctx: Context) {
    private val p = ctx.getSharedPreferences("iris", Context.MODE_PRIVATE)

    var apiKey: String
        get() = p.getString("api_key", "") ?: ""
        set(v) = p.edit().putString("api_key", v.trim()).apply()

    var model: String
        get() = p.getString("model", DEFAULT_MODEL) ?: DEFAULT_MODEL
        set(v) = p.edit().putString("model", v.trim().removePrefix("models/")).apply()

    var irisVoice: String
        get() = p.getString("iris_voice", "Sulafat") ?: "Sulafat"
        set(v) = p.edit().putString("iris_voice", v).apply()

    var adamVoice: String
        get() = p.getString("adam_voice", "Charon") ?: "Charon"
        set(v) = p.edit().putString("adam_voice", v).apply()

    var userName: String
        get() = p.getString("user_name", "") ?: ""
        set(v) = p.edit().putString("user_name", v.trim()).apply()

    var search: Boolean
        get() = p.getBoolean("search", true)
        set(v) = p.edit().putBoolean("search", v).apply()

    var easyWake: Boolean
        get() = p.getBoolean("easy_wake", false)
        set(v) = p.edit().putBoolean("easy_wake", v).apply()

    var halfDuplex: Boolean
        get() = p.getBoolean("half_duplex", false)
        set(v) = p.edit().putBoolean("half_duplex", v).apply()

    companion object {
        const val DEFAULT_MODEL = "gemini-3.8-live"
        val FALLBACK_MODELS = listOf(
            "gemini-3.8-live",
            "gemini-2.5-flash-native-audio-preview-12-2025",
            "gemini-2.5-flash-native-audio-preview-09-2025"
        )
        val VOICES = listOf(
            "Sulafat", "Kore", "Aoede", "Leda", "Zephyr", "Callirrhoe", "Autonoe", "Despina",
            "Erinome", "Laomedeia", "Achernar", "Gacrux", "Pulcherrima", "Vindemiatrix",
            "Charon", "Orus", "Puck", "Fenrir", "Iapetus", "Enceladus", "Umbriel", "Algieba",
            "Algenib", "Rasalgethi", "Alnilam", "Schedar", "Achird", "Zubenelgenubi",
            "Sadachbia", "Sadaltager"
        )
    }
}
