package com.softcode.irisadam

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
 * Gemini Live API over a WebSocket: streams mic audio up, plays the voice that comes back,
 * and hands tool calls to the app. Tries the next model if one is not available.
 */
class GeminiLive(
    private val apiKey: String,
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
        fun onClosed(reason: String, error: Boolean)
    }

    private val models = models.map { it.trim().removePrefix("models/") }.filter { it.isNotBlank() }.distinct()
    private var modelIdx = 0
    private val client = OkHttpClient.Builder()
        .pingInterval(20, TimeUnit.SECONDS)
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .build()

    @Volatile private var ws: WebSocket? = null
    @Volatile var ready = false
        private set
    @Volatile private var closedByUs = false
    private val pending = ArrayList<String>()

    val model: String get() = models.getOrElse(modelIdx) { "" }

    fun connect() {
        ready = false
        val url = "wss://generativelanguage.googleapis.com/ws/google.ai.generativelanguage.v1beta." +
            "GenerativeService.BidiGenerateContent?key=" + URLEncoder.encode(apiKey, "UTF-8")
        val req = Request.Builder().url(url).build()
        ws = client.newWebSocket(req, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                webSocket.send(setupJson().toString())
            }

            override fun onMessage(webSocket: WebSocket, text: String) = handle(text)

            override fun onMessage(webSocket: WebSocket, bytes: ByteString) = handle(bytes.utf8())

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                webSocket.close(1000, null)
                ended(webSocket, "($code) $reason")
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                val extra = response?.let { " HTTP ${it.code}" } ?: ""
                ended(webSocket, (t.message ?: t.javaClass.simpleName) + extra)
            }
        })
    }

    private fun ended(webSocket: WebSocket, reason: String) {
        if (webSocket !== ws) return
        ws = null
        val r = reason.lowercase()
        if (!ready && !closedByUs) {
            if (useSearch && (r.contains("search") || r.contains("tool"))) {
                EventLog.add("Google Search tool is model par nahi chala, bina search ke dobara try")
                useSearch = false
                connect()
                return
            }
            val modelProblem = r.contains("not found") || r.contains("not supported") ||
                r.contains("unsupported") || r.contains("model")
            if (modelProblem && modelIdx < models.size - 1) {
                EventLog.add("Model '$model' nahi chala: $reason")
                modelIdx++
                EventLog.add("Ab '$model' try kar rahe hain")
                connect()
                return
            }
        }
        ready = false
        l.onClosed(reason, !closedByUs)
    }

    private fun setupJson(): JSONObject {
        val gen = JSONObject()
            .put("responseModalities", JSONArray().put("AUDIO"))
            .put(
                "speechConfig", JSONObject().put(
                    "voiceConfig", JSONObject().put(
                        "prebuiltVoiceConfig", JSONObject().put("voiceName", voice)
                    )
                )
            )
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
        return JSONObject().put("setup", setup)
    }

    private fun handle(text: String) {
        val o = try { JSONObject(text) } catch (e: Exception) { return }
        if (o.has("setupComplete")) {
            val toSend: List<String>
            synchronized(pending) {
                ready = true
                toSend = ArrayList(pending)
                pending.clear()
            }
            toSend.forEach { ws?.send(it) }
            l.onReady(model)
        }
        o.optJSONObject("serverContent")?.let { sc ->
            if (sc.optBoolean("interrupted")) l.onInterrupted()
            sc.optJSONObject("inputTranscription")?.optString("text")?.let { if (it.isNotBlank()) l.onInputText(it) }
            sc.optJSONObject("outputTranscription")?.optString("text")?.let { if (it.isNotBlank()) l.onOutputText(it) }
            sc.optJSONObject("modelTurn")?.optJSONArray("parts")?.let { parts ->
                for (i in 0 until parts.length()) {
                    val data = parts.optJSONObject(i)?.optJSONObject("inlineData")?.optString("data") ?: continue
                    if (data.isEmpty()) continue
                    try {
                        l.onAudio(Base64.decode(data, Base64.DEFAULT))
                    } catch (_: IllegalArgumentException) {
                    }
                }
            }
            if (sc.optBoolean("turnComplete")) l.onTurnComplete()
        }
        o.optJSONObject("toolCall")?.optJSONArray("functionCalls")?.let { calls ->
            for (i in 0 until calls.length()) {
                val c = calls.optJSONObject(i) ?: continue
                l.onToolCall(c.optString("id"), c.optString("name"), c.optJSONObject("args") ?: JSONObject())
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
        send(
            JSONObject().put(
                "realtimeInput", JSONObject().put(
                    "audio", JSONObject().put("data", b64).put("mimeType", "audio/pcm;rate=16000")
                )
            )
        )
    }

    fun sendImage(jpeg: ByteArray) {
        val b64 = Base64.encodeToString(jpeg, Base64.NO_WRAP)
        send(
            JSONObject().put(
                "realtimeInput", JSONObject().put(
                    "video", JSONObject().put("data", b64).put("mimeType", "image/jpeg")
                )
            )
        )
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
}
