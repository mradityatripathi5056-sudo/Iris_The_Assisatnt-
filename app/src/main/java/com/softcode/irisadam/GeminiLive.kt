package com.softcode.irisadam

import android.content.Context
import android.util.Base64
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/**
 * Gemini Live API over a WebSocket. Streams mic audio up, plays the voice that comes back,
 * hands tool calls to the app. If a model is missing or hits its limit, it switches to the
 * next model (and then the backup API key) on its own, even in the middle of a conversation.
 */
class GeminiLive(
    private val ctx: Context,
    keys: List<String>,
    models: List<String>,
    private val voice: String,
    private val system: String,
    private val functionDecls: JSONArray,
    private var useSearch: Boolean,
    private val l: Listener
) {
    interface Listener {
        fun onReady(model: String)
        fun onAudio(pcm: ByteArray)
        fun onInterrupted()
        fun onTurnComplete()
        fun onInputText(t: String)
        fun onOutputText(t: String)
        fun onToolCall(id: String, name: String, args: JSONObject)
        fun onSwitched(model: String)
        fun onClosed(reason: String, error: Boolean)
    }

    private data class Route(val key: String, val model: String)

    private val routes: List<Route> = run {
        val ms = models.map { it.trim().removePrefix("models/") }.filter { it.isNotBlank() }.distinct()
        val ks = keys.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        val all = ks.flatMap { k -> ms.map { m -> Route(k, m) } }
        val healthy = all.filter { Health.ok(ctx, it.key, it.model) }.ifEmpty { all }
        // the route that worked last time goes first, so no time is lost on ones that fail
        val good = Health.lastGood(ctx)
        healthy.sortedBy { if (Health.id(it.key, it.model) == good) 0 else 1 }
    }
    private var idx = 0
    private val client = sharedClient
    @Volatile private var startedAt = 0L
    @Volatile private var think = true

    @Volatile private var ws: WebSocket? = null
    @Volatile var ready = false
        private set
    @Volatile private var everReady = false
    @Volatile private var closedByUs = false
    @Volatile private var fastVad = true
    private val pending = ArrayList<String>()
    /** Search as the user set it; useSearch may be stripped per model below. */
    private val wantSearch = useSearch

    init {
        // Start from the flags that worked last time on this model, so a model
        // that rejected fast VAD / thinking / search does not cost a failed
        // connect (and the ended() retry cascade) on every single session.
        routes.firstOrNull()?.let { loadFlags(it.model) }
    }

    /** Loads persisted working flags for [model]; defaults (all on) if none saved. */
    private fun loadFlags(model: String) {
        val parts = Health.flags(ctx, model)?.split(",")
        if (parts != null && parts.size == 3) {
            fastVad = parts[0] == "1"
            think = parts[1] == "1"
            useSearch = wantSearch && parts[2] == "1"
        } else {
            fastVad = true
            think = true
            useSearch = wantSearch
        }
    }

    /** One bad listener callback must not kill the socket or skip the rest. */
    private fun safe(block: () -> Unit) {
        try {
            block()
        } catch (e: Exception) {
            EventLog.add("Listener error: ${e.message}")
        }
    }

    val model: String get() = routes.getOrNull(idx)?.model ?: ""

    fun connect() {
        val r = routes.getOrNull(idx)
        if (r == null) {
            l.onClosed("Koi model/API key nahi chala", true)
            return
        }
        ready = false
        startedAt = System.currentTimeMillis()
        val url = "wss://generativelanguage.googleapis.com/ws/google.ai.generativelanguage.v1beta." +
            "GenerativeService.BidiGenerateContent?key=" + URLEncoder.encode(r.key, "UTF-8")
        ws = client.newWebSocket(Request.Builder().url(url).build(), object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                webSocket.send(setupJson(r.model).toString())
            }

            override fun onMessage(webSocket: WebSocket, text: String) = handle(text)

            override fun onMessage(webSocket: WebSocket, bytes: ByteString) = handle(bytes.utf8())

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                webSocket.close(1000, null)
                ended(webSocket, code, reason)
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                ended(webSocket, response?.code ?: -1, (t.message ?: t.javaClass.simpleName))
            }
        })
    }

    private fun isLimit(code: Int, r: String) =
        code == 429 || listOf("quota", "exhausted", "rate limit", "rate_limit", "too many requests", "resource_exhausted").any { r.contains(it) }

    private fun isModelProblem(r: String) =
        listOf("not found", "not supported", "unsupported", "invalid model", "does not exist", "is not available").any { r.contains(it) }

    private fun isKeyProblem(code: Int, r: String) =
        code == 401 || code == 403 || listOf("api key", "api_key", "permission denied", "unauthenticated", "billing").any { r.contains(it) }

    private fun ended(webSocket: WebSocket, code: Int, reason: String) {
        if (webSocket !== ws) return
        ws = null
        val wasReady = ready
        ready = false
        if (closedByUs) {
            l.onClosed(reason, false)
            return
        }
        val r = reason.lowercase()
        val route = routes.getOrNull(idx)
        if (!wasReady && fastVad && (r.contains("realtime") || r.contains("activity") || r.contains("sensitivity") || r.contains("invalid json") || r.contains("unknown name"))) {
            EventLog.add("Fast listening setting is model par nahi chali, normal setting se dobara")
            fastVad = false
            connect()
            return
        }
        if (!wasReady && think && r.contains("think")) {
            think = false
            connect()
            return
        }
        if (!wasReady && useSearch && (r.contains("search") || r.contains("tool"))) {
            EventLog.add("Google Search is model par nahi chala, bina search ke dobara")
            useSearch = false
            connect()
            return
        }
        val switchable = isLimit(code, r) || (!wasReady && (isModelProblem(r) || isKeyProblem(code, r)))
        if (switchable && route != null) {
            Health.markBad(ctx, route.key, route.model, if (isLimit(code, r)) 60 else 24 * 60)
            if (idx < routes.size - 1) {
                EventLog.add("'${route.model}' nahi chala ($reason). Agla try kar rahe hain...")
                idx++
                routes.getOrNull(idx)?.let { loadFlags(it.model) }
                connect()
                if (wasReady || everReady) {
                    sendText("[EVENT] Connection badla gaya. Baat wahin se aage badhao, user ko chhota sa bolo 'haan, boliye' agar kuch adhoora tha.")
                }
                l.onSwitched(model)
                return
            }
            l.onClosed("Saare models ki limit khatam ya error: $reason", true)
            return
        }
        if (!wasReady && !everReady && idx < routes.size - 1) {
            EventLog.add("'${route?.model}' se judte waqt error ($code) $reason. Agla try kar rahe hain...")
            // skip it for a few hours, so every wake-up doesn't waste time on it again
            if (route != null && code != -1) Health.markBad(ctx, route.key, route.model, 6 * 60)
            idx++
            routes.getOrNull(idx)?.let { loadFlags(it.model) }
            connect()
            return
        }
        l.onClosed("($code) $reason", true)
    }

    private fun setupJson(model: String): JSONObject {
        val gen = JSONObject()
            .put("responseModalities", JSONArray().put("AUDIO"))
            .put("speechConfig", JSONObject().put("voiceConfig", JSONObject().put("prebuiltVoiceConfig", JSONObject().put("voiceName", voice))))
        // no silent "thinking" before speaking: replies start sooner
        if (think) gen.put("thinkingConfig", JSONObject().put("thinkingBudget", 0))
        val tools = JSONArray().put(JSONObject().put("functionDeclarations", functionDecls))
        if (useSearch) tools.put(JSONObject().put("googleSearch", JSONObject()))
        val setup = JSONObject()
            .put("model", "models/$model")
            .put("generationConfig", gen)
            .put("systemInstruction", JSONObject().put("parts", JSONArray().put(JSONObject().put("text", system))))
            .put("tools", tools)
            .put("inputAudioTranscription", JSONObject())
            .put("outputAudioTranscription", JSONObject())
            .put("contextWindowCompression", JSONObject().put("slidingWindow", JSONObject()))
        if (fastVad) {
            // answer sooner after the user stops talking
            setup.put(
                "realtimeInputConfig", JSONObject().put(
                    "automaticActivityDetection", JSONObject()
                        .put("startOfSpeechSensitivity", "START_SENSITIVITY_HIGH")
                        .put("endOfSpeechSensitivity", "END_SENSITIVITY_HIGH")
                        .put("prefixPaddingMs", 100)
                        .put("silenceDurationMs", 350)
                )
            )
        }
        return JSONObject().put("setup", setup)
    }

    private fun handle(text: String) {
        val o = try { JSONObject(text) } catch (e: Exception) { return }
        if (o.has("setupComplete")) {
            val toSend: List<String>
            synchronized(pending) {
                ready = true
                everReady = true
                routes.getOrNull(idx)?.let {
                    Health.setGood(ctx, it.key, it.model)
                    // remember which flags this model accepted; search counts as
                    // fine when the user had it off (not a model rejection)
                    Health.saveFlags(ctx, it.model, fastVad, think, useSearch || !wantSearch)
                }
                EventLog.add("Gemini juda ${System.currentTimeMillis() - startedAt} ms mein ($model)")
                toSend = ArrayList(pending)
                pending.clear()
            }
            toSend.forEach { ws?.send(it) }
            safe { l.onReady(model) }
        }
        o.optJSONObject("serverContent")?.let { sc ->
            if (sc.optBoolean("interrupted")) safe { l.onInterrupted() }
            sc.optJSONObject("inputTranscription")?.optString("text")?.let { if (it.isNotBlank()) safe { l.onInputText(it) } }
            sc.optJSONObject("outputTranscription")?.optString("text")?.let { if (it.isNotBlank()) safe { l.onOutputText(it) } }
            sc.optJSONObject("modelTurn")?.optJSONArray("parts")?.let { parts ->
                for (i in 0 until parts.length()) {
                    val data = parts.optJSONObject(i)?.optJSONObject("inlineData")?.optString("data") ?: continue
                    if (data.isEmpty()) continue
                    val pcm = try {
                        Base64.decode(data, Base64.DEFAULT)
                    } catch (_: IllegalArgumentException) {
                        null
                    }
                    if (pcm != null) safe { l.onAudio(pcm) }
                }
            }
            if (sc.optBoolean("turnComplete")) safe { l.onTurnComplete() }
        }
        o.optJSONObject("toolCall")?.optJSONArray("functionCalls")?.let { calls ->
            for (i in 0 until calls.length()) {
                val c = calls.optJSONObject(i) ?: continue
                safe { l.onToolCall(c.optString("id"), c.optString("name"), c.optJSONObject("args") ?: JSONObject()) }
            }
        }
        if (o.has("goAway")) EventLog.add("Gemini: session jaldi khatam hoga")
        o.optJSONObject("error")?.let { EventLog.add("Gemini error: " + it.optString("message")) }
    }

    private fun send(o: JSONObject) {
        val s = o.toString()
        synchronized(pending) {
            if (!ready) {
                if (pending.size < 400) pending.add(s)
                return
            }
        }
        ws?.send(s)
    }

    fun sendAudio(buf: ByteArray, len: Int) {
        val b64 = Base64.encodeToString(buf, 0, len, Base64.NO_WRAP)
        send(JSONObject().put("realtimeInput", JSONObject().put("audio", JSONObject().put("data", b64).put("mimeType", "audio/pcm;rate=16000"))))
    }

    fun sendImage(jpeg: ByteArray) {
        val b64 = Base64.encodeToString(jpeg, Base64.NO_WRAP)
        send(JSONObject().put("realtimeInput", JSONObject().put("video", JSONObject().put("data", b64).put("mimeType", "image/jpeg"))))
    }

    /** Typed command or phone event. */
    fun sendText(t: String) {
        send(JSONObject().put("realtimeInput", JSONObject().put("text", t)))
    }

    fun sendToolResponse(id: String, name: String, result: JSONObject) {
        val fr = JSONObject().put("name", name).put("response", result)
        if (id.isNotEmpty()) fr.put("id", id)
        send(JSONObject().put("toolResponse", JSONObject().put("functionResponses", JSONArray().put(fr))))
    }

    fun close() {
        closedByUs = true
        try {
            ws?.close(1000, "bye")
        } catch (_: Exception) {
        }
    }

    /** Remembers models/keys that hit a limit, and skips them for a while. */
    object Health {
        private fun p(ctx: Context) = ctx.getSharedPreferences("model_health", Context.MODE_PRIVATE)
        private fun k(key: String, model: String) = key.takeLast(6) + "|" + model

        fun ok(ctx: Context, key: String, model: String) = p(ctx).getLong(k(key, model), 0) < System.currentTimeMillis()

        fun markBad(ctx: Context, key: String, model: String, minutes: Int) {
            p(ctx).edit().putLong(k(key, model), System.currentTimeMillis() + minutes * 60_000L).apply()
        }

        fun reset(ctx: Context) = p(ctx).edit().clear().apply()

        fun id(key: String, model: String) = k(key, model)
        fun lastGood(ctx: Context) = p(ctx).getString("last_good", "") ?: ""
        fun setGood(ctx: Context, key: String, model: String) = p(ctx).edit().putString("last_good", k(key, model)).apply()

        /** Working setup flags per model, as "fastVad,thinking,search" of 1/0. */
        fun flags(ctx: Context, model: String): String? = p(ctx).getString("flags|" + model, null)

        fun saveFlags(ctx: Context, model: String, fastVad: Boolean, think: Boolean, search: Boolean) {
            val v = (if (fastVad) "1" else "0") + "," + (if (think) "1" else "0") + "," + (if (search) "1" else "0")
            p(ctx).edit().putString("flags|" + model, v).apply()
        }
    }

    companion object {
        /** One client for all sessions: DNS and TLS are reused, so connecting is faster. */
        val sharedClient: OkHttpClient by lazy {
            OkHttpClient.Builder()
                .pingInterval(20, TimeUnit.SECONDS)
                .readTimeout(0, TimeUnit.MILLISECONDS)
                .build()
        }
    }
}
