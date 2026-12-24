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

    private fun s(d: String) = p("STRING", d)
    private fun i(d: String) = p("INTEGER", d)
    private fun b(d: String) = p("BOOLEAN", d)
    private val confirmed get() = b("true only after the user clearly said yes to this exact action")
    private val dictated get() = b("true when the user themself said both the person and what to send (or, for calls, the person) in their request")
    private const val WHEN = "local date and time as 'YYYY-MM-DD HH:MM' (24h), or just 'HH:MM' for today"

    fun declarations(): JSONArray = JSONArray()
        // screen and apps
        .put(f("open_app", "Open an installed app by name or nickname (insta, yt, hotstar...). The result includes an APP GUIDE: where that app's buttons, tabs and menus are.", mapOf("name" to s("app name")), listOf("name")))
        .put(f("app_guide", "How to use an app: where its buttons, tabs and menus are, plus direct links, for 140 common Indian apps. Call before working inside an app you have no guide for yet. app='general' gives general tips.",
            mapOf("app" to s("app name, e.g. Instagram, Swiggy, Settings, general")), listOf("app")))
        .put(f("read_screen", "Read the screen as a numbered list of buttons, inputs and texts with their position. Screen Reading Always On: look before acting in an app and verify after; results already include the new screen after open_app, tap, type_text, scroll or press."))
        .put(f("look_at_screen", "Take a screenshot and look at it (photos, videos, games, or when read_screen is not enough)."))
        .put(f("tap", "Tap an element on screen.", mapOf("target" to s("element number from the latest screen list like '12' (best), or the exact visible text")), listOf("target")))
        .put(f("tap_point", "Tap a point seen in look_at_screen. x and y from 0 to 1000 (0,0 = top-left of the screen). Use only when tap by number or text is not possible.",
            mapOf("x" to i("0-1000 from left"), "y" to i("0-1000 from top")), listOf("x", "y")))
        .put(f("type_text", "Type text into an input box.", mapOf("text" to s("text to type"), "target" to s("optional element number or text of the input box"),
            "submit" to b("true to press Enter / Search on the keyboard after typing (search boxes, address bars)")), listOf("text")))
        .put(f("scroll", "Scroll the screen.", mapOf("direction" to p("STRING", "direction", listOf("up", "down", "left", "right"))), listOf("direction")))
        .put(f("press", "Press a system button. screenshot = save a screenshot to the gallery.", mapOf("button" to p("STRING", "button", listOf("back", "home", "recents", "notifications", "quick_settings", "lock", "screenshot", "power"))), listOf("button")))
        .put(f("lock_phone", "Lock the phone screen now (user says: lock the phone, phone lock karo, screen band karo)."))
        .put(f("open_settings", "Open a phone Settings page directly.", mapOf(
            "page" to p("STRING", "settings page", listOf("main", "wifi", "bluetooth", "mobile_network", "data_usage", "hotspot", "airplane", "display", "night_light",
                "wallpaper", "sound", "dnd", "notifications", "battery", "battery_saver", "storage", "apps", "default_apps", "location", "security", "privacy",
                "accounts", "language", "keyboard", "date_time", "accessibility", "developer", "about", "nfc", "vpn", "cast", "update")),
            "app" to s("app name, for page apps (app info: storage, cache, force stop, permissions) or notifications")), listOf("page")))
        .put(f("send_photo", "Send a picture to someone: a screenshot of the current screen, the latest screenshot, or the latest photo in the gallery. WhatsApp by default.", mapOf(
            "to" to s("contact name or number"),
            "source" to p("STRING", "what to send", listOf("screenshot", "last_screenshot", "last_photo")),
            "caption" to s("optional text with the picture"),
            "app" to s("optional, default WhatsApp. Other apps (Telegram, Instagram, Gmail...) open their share screen"),
            "confirmed" to confirmed, "user_dictated" to dictated), listOf("source")))
        // contacts
        .put(f("find_contact", "Find a contact's phone numbers by name.", mapOf("name" to s("contact name")), listOf("name")))
        .put(f("add_contact", "Save a new contact.", mapOf("name" to s("name"), "number" to s("phone number")), listOf("name", "number")))
        .put(f("update_contact", "Change a contact's name or number. Ask the user to confirm first.",
            mapOf("name" to s("current contact name"), "new_name" to s("new name, optional"), "new_number" to s("new number, optional"), "confirmed" to confirmed), listOf("name")))
        .put(f("delete_contact", "Delete a contact. Ask the user to confirm first.", mapOf("name" to s("contact name"), "confirmed" to confirmed), listOf("name")))
        // calls
        .put(f("call_log", "Recent calls.", mapOf("kind" to p("STRING", "which calls", listOf("all", "missed", "incoming", "outgoing")), "limit" to i("how many, default 8"))))
        .put(f("make_call", "Make a phone call immediately when the user asks; do not ask for confirmation unless the person is unclear.", mapOf("to" to s("contact name or phone number"), "confirmed" to confirmed, "user_dictated" to dictated), listOf("to")))
        .put(f("answer_call", "Answer the call that is ringing now."))
        .put(f("reject_call", "Decline the call that is ringing now."))
        // messages
        .put(f("send_sms", "Send an SMS.", mapOf("to" to s("contact name or number"), "message" to s("exact text"), "confirmed" to confirmed, "user_dictated" to dictated), listOf("to", "message")))
        .put(f("read_sms", "Read recent SMS (OTP messages are hidden).", mapOf("from" to s("optional sender name or number"), "limit" to i("how many, default 5"))))
        .put(f("send_whatsapp", "Send a WhatsApp message to anyone.", mapOf("to" to s("contact name or number"), "message" to s("exact text"), "confirmed" to confirmed, "user_dictated" to dictated), listOf("to", "message")))
        .put(f("whatsapp_reply", "Reply to someone who recently messaged on WhatsApp (works without opening WhatsApp).", mapOf("to" to s("chat name"), "message" to s("exact text"), "confirmed" to confirmed, "user_dictated" to dictated), listOf("to", "message")))
        .put(f("read_whatsapp", "Recent WhatsApp messages: one chat, or a list of chats with unread messages.", mapOf("chat" to s("optional chat or group name"))))
        .put(f("whatsapp_call", "WhatsApp voice call, or video call with video=true.", mapOf("to" to s("contact name or number"), "video" to b("true for video call"), "confirmed" to confirmed, "user_dictated" to dictated), listOf("to")))
        .put(f("chat_mode", "Open a WhatsApp chat and follow it: new messages from that person come to you as events. auto=true means you chat with them yourself as Nova (the user's assistant) for some minutes without asking the user.",
            mapOf("contact" to s("contact or chat name, empty to stop"), "auto" to b("true = you reply on your own"), "minutes" to i("how long, 1-15, default 5")), listOf("contact")))
        .put(f("chat_send", "Send a message in the chat that chat_mode opened.", mapOf("message" to s("text"), "confirmed" to confirmed, "user_dictated" to b("true when the user told you what to say")), listOf("message")))
        .put(f("unlock_phone", "Unlock the phone (needed for screen tasks while it is locked). If the user has PIN unlock on, they must say their code word.",
            mapOf("code" to s("the code word exactly as the user just said it, if they said one")), listOf()))
        .put(f("set_busy_mode", "Busy/driving mode: automatically reply once to personal WhatsApp chats.", mapOf("on" to b("on or off"), "message" to s("optional reply text")), listOf("on")))
        .put(f("read_notifications", "Read the latest notifications, optionally from one app.", mapOf("app" to s("optional app name"))))
        // time
        .put(f("set_alarm", "Set an alarm in the clock app.", mapOf("hour" to i("0-23"), "minute" to i("0-59"), "label" to s("optional label")), listOf("hour", "minute")))
        .put(f("set_timer", "Start a timer.", mapOf("seconds" to i("length in seconds"), "label" to s("optional label")), listOf("seconds")))
        .put(f("add_reminder", "Remind the user later, by voice and notification.", mapOf("text" to s("what to remind"), "at" to s(WHEN), "in_minutes" to i("or: after how many minutes")), listOf("text")))
        .put(f("list_reminders", "List upcoming reminders."))
        .put(f("cancel_reminder", "Cancel a reminder.", mapOf("which" to s("words from the reminder text, or its id")), listOf("which")))
        .put(f("calendar_events", "Calendar events.", mapOf("day" to s("'today', 'tomorrow' or 'YYYY-MM-DD'"), "days" to i("how many days, default 1"))))
        .put(f("add_event", "Add a calendar event.", mapOf("title" to s("title"), "at" to s(WHEN), "minutes" to i("length, default 60")), listOf("title", "at")))
        // notes and memory
        .put(f("note_add", "Add an item to a note list (to-do, shopping...).", mapOf("text" to s("item"), "list" to s("list name, default 'todo'")), listOf("text")))
        .put(f("note_list", "Read a note list, or all lists.", mapOf("list" to s("optional list name"))))
        .put(f("note_remove", "Remove or tick off an item.", mapOf("which" to s("item number or words from it"), "list" to s("list name, default 'todo'")), listOf("which")))
        .put(f("remember", "Remember a fact about the user for the future.", mapOf("fact" to s("the fact, in short")), listOf("fact")))
        .put(f("forget", "Forget a remembered fact.", mapOf("what" to s("words from the fact")), listOf("what")))
        .put(f("daily_brief", "Today's summary: time, battery, missed calls, unread WhatsApp, calendar, reminders, to-dos."))
        // phone settings
        .put(f("quick_toggle", "Switch a quick setting on or off.", mapOf("setting" to p("STRING", "setting", listOf("wifi", "bluetooth", "hotspot", "mobile_data", "airplane", "location", "auto_rotate", "battery_saver", "nfc"))), listOf("setting")))
        .put(f("set_dnd", "Do Not Disturb on or off.", mapOf("on" to b("on or off")), listOf("on")))
        .put(f("set_brightness", "Screen brightness.", mapOf("level" to i("0-100")), listOf("level")))
        .put(f("flashlight", "Torch on or off.", mapOf("on" to b("true = on")), listOf("on")))
        .put(f("volume", "Media volume.", mapOf("action" to p("STRING", "action", listOf("up", "down", "mute", "unmute", "set")), "level" to i("0-100, only for set")), listOf("action")))
        .put(f("game_mode", "Game mode: DND on, full brightness, open the game. Never play online games for the user.", mapOf("on" to b("on or off"), "game" to s("optional game app name")), listOf("on")))
        .put(f("run_routine", "Run a routine of several settings.", mapOf("name" to p("STRING", "routine", listOf("good_night", "good_morning", "driving", "meeting", "home"))), listOf("name")))
        // media and places
        .put(f("media", "Control playback.", mapOf("action" to p("STRING", "action", listOf("play_pause", "next", "previous"))), listOf("action")))
        .put(f("play_music", "Play a song, artist, playlist or mood in a music app. Use app=youtube ONLY if the user said YouTube.",
            mapOf("query" to s("song / artist / playlist / mood, e.g. 'Arijit Singh sad songs'"),
                "app" to p("STRING", "app", listOf("any", "youtube_music", "spotify", "jiosaavn", "gaana", "wynk", "amazon music", "youtube"))), listOf("query")))
        .put(f("take_photo", "Open the camera and take a photo.", mapOf("selfie" to b("true for front camera"))))
        .put(f("maps", "Google Maps: navigate somewhere or search nearby places.", mapOf("query" to s("place or 'petrol pump near me'"), "navigate" to b("true to start navigation")), listOf("query")))
        .put(f("open_link", "Open a web link.", mapOf("url" to s("https link")), listOf("url")))
        .put(f("youtube_search", "Search YouTube.", mapOf("query" to s("what to search")), listOf("query")))
        .put(f("device_status", "Current time, battery and the open app."))
        .put(f("list_connectors", "List connectors Nova can open: Gmail, Google Calendar, Drive, GitHub, Spotify, WhatsApp, Telegram, Notion, Maps, and whether each app is installed. Real account sync needs the user's login/API key."))
        .put(f("open_connector", "Open a connector app (or its official website if the app is missing): gmail, calendar, drive, github, spotify, whatsapp, telegram, notion, maps.", mapOf("name" to s("connector name")), listOf("name")))
        // conversation
        .put(f("keep_listening", "Keep the conversation open longer (chat, translator, long talk).", mapOf("minutes" to i("1-15")), listOf("minutes")))
        .put(f("end_conversation", "End the conversation after saying goodbye."))
}
