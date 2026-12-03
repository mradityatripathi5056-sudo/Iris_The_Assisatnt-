package com.softcode.irisadam

import org.json.JSONArray
import org.json.JSONObject

/** Function declarations Gemini sees. */
object Tools {
    private fun p(type: String, desc: String, enum: List<String>? = null): JSONObject {
        val o = JSONObject().put("type", type).put("description", desc)
        if (enum != null) o.put("enum", JSONArray(enum))
        return o
    }

    private fun f(
        name: String,
        desc: String,
        props: Map<String, JSONObject> = emptyMap(),
        required: List<String> = emptyList()
    ): JSONObject {
        val o = JSONObject().put("name", name).put("description", desc)
        if (props.isNotEmpty()) {
            val pr = JSONObject()
            for ((k, v) in props) pr.put(k, v)
            val params = JSONObject().put("type", "OBJECT").put("properties", pr)
            if (required.isNotEmpty()) params.put("required", JSONArray(required))
            o.put("parameters", params)
        }
        return o
    }

    private val confirmed = p("BOOLEAN", "true only after the user clearly said yes to this exact action")

    fun declarations(): JSONArray = JSONArray()
        .put(f("open_app", "Open an installed app by its name, e.g. WhatsApp, YouTube, Camera, Settings.",
            mapOf("name" to p("STRING", "app name")), listOf("name")))
        .put(f("read_screen", "Read what is on the screen now as a numbered list of texts, buttons and inputs."))
        .put(f("look_at_screen", "Take a screenshot and look at it, for images, videos, games or when read_screen is not enough."))
        .put(f("tap", "Tap an element on screen.",
            mapOf("target" to p("STRING", "element number from read_screen like '12', or the visible text")), listOf("target")))
        .put(f("type_text", "Type text into an input box (search box, message box).",
            mapOf(
                "text" to p("STRING", "text to type"),
                "target" to p("STRING", "optional element number or text of the input box")
            ), listOf("text")))
        .put(f("scroll", "Scroll the screen.",
            mapOf("direction" to p("STRING", "direction", listOf("up", "down", "left", "right"))), listOf("direction")))
        .put(f("press", "Press a system button.",
            mapOf("button" to p("STRING", "button", listOf("back", "home", "recents", "notifications", "quick_settings", "lock", "screenshot", "power"))),
            listOf("button")))
        .put(f("find_contact", "Find a contact's phone numbers by name.",
            mapOf("name" to p("STRING", "contact name")), listOf("name")))
        .put(f("send_whatsapp", "Send a WhatsApp message. Ask the user to confirm first.",
            mapOf(
                "to" to p("STRING", "contact name or phone number"),
                "message" to p("STRING", "exact message text"),
                "confirmed" to confirmed
            ), listOf("to", "message")))
        .put(f("send_sms", "Send an SMS. Ask the user to confirm first.",
            mapOf(
                "to" to p("STRING", "contact name or phone number"),
                "message" to p("STRING", "exact message text"),
                "confirmed" to confirmed
            ), listOf("to", "message")))
        .put(f("make_call", "Make a phone call. Ask the user to confirm first.",
            mapOf("to" to p("STRING", "contact name or phone number"), "confirmed" to confirmed), listOf("to")))
        .put(f("read_notifications", "Read the latest notifications, optionally only from one app.",
            mapOf("app" to p("STRING", "optional app name, e.g. WhatsApp"))))
        .put(f("set_alarm", "Set an alarm.",
            mapOf(
                "hour" to p("INTEGER", "hour 0-23"),
                "minute" to p("INTEGER", "minute 0-59"),
                "label" to p("STRING", "optional label")
            ), listOf("hour", "minute")))
        .put(f("set_timer", "Start a timer.",
            mapOf("seconds" to p("INTEGER", "length in seconds"), "label" to p("STRING", "optional label")), listOf("seconds")))
        .put(f("flashlight", "Turn the torch on or off.",
            mapOf("on" to p("BOOLEAN", "true = on")), listOf("on")))
        .put(f("volume", "Change media volume.",
            mapOf(
                "action" to p("STRING", "action", listOf("up", "down", "mute", "unmute", "set")),
                "level" to p("INTEGER", "0-100, only for set")
            ), listOf("action")))
        .put(f("media", "Control music or video playback.",
            mapOf("action" to p("STRING", "action", listOf("play_pause", "next", "previous"))), listOf("action")))
        .put(f("open_link", "Open a web link in the browser.",
            mapOf("url" to p("STRING", "https link")), listOf("url")))
        .put(f("youtube_search", "Search YouTube and open the results.",
            mapOf("query" to p("STRING", "what to search")), listOf("query")))
        .put(f("device_status", "Current time, date, battery and the app that is open."))
        .put(f("end_conversation", "End the conversation after saying goodbye."))
}
