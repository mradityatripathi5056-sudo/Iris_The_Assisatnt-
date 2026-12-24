package com.softcode.irisadam

import android.content.Context
import android.os.SystemClock
import org.json.JSONObject
import org.vosk.Model
import org.vosk.Recognizer
import java.io.File
import java.io.FileOutputStream

/**
 * Offline wake word with Vosk (Indian English model inside the APK).
 * Fires when "Nova" or "Adam" is heard anywhere in a sentence.
 */
class WakeWord(private val ctx: Context, private val easy: Boolean) {
    private var model: Model? = null
    private var rec: Recognizer? = null
    private var cooldownUntil = 0L

    /** What the wake word engine heard last, shown in the app's test section. */
    @Volatile var lastHeard = ""

    fun load(): Boolean {
        val dir = File(ctx.filesDir, "vosk-model")
        val stamp = try {
            ctx.packageManager.getPackageInfo(ctx.packageName, 0).lastUpdateTime
        } catch (e: Exception) {
            0L
        }
        val marker = File(dir, ".ok-$stamp")
        if (!marker.exists()) {
            val has = ctx.assets.list("model")?.isNotEmpty() == true
            if (!has) {
                EventLog.add("Wake word model APK mein nahi mila")
                return false
            }
            EventLog.add("Wake word model taiyaar ho raha hai (pehli baar thoda time lagega)...")
            dir.deleteRecursively()
            copyAssets("model", dir)
            marker.createNewFile()
        }
        val m = Model(dir.absolutePath)
        model = m
        rec = if (easy) Recognizer(m, 16000f, GRAMMAR) else Recognizer(m, 16000f)
        return true
    }

    private fun copyAssets(path: String, dest: File) {
        val list = ctx.assets.list(path) ?: emptyArray()
        if (list.isEmpty()) {
            dest.parentFile?.mkdirs()
            ctx.assets.open(path).use { inp -> FileOutputStream(dest).use { inp.copyTo(it) } }
        } else {
            dest.mkdirs()
            for (n in list) copyAssets("$path/$n", File(dest, n))
        }
    }

    /** Returns "Nova" or "Adam" when the name is heard, otherwise null. */
    fun feed(buf: ByteArray, n: Int): String? {
        val r = rec ?: return null
        val final = r.acceptWaveForm(buf, n)
        val json = if (final) r.result else r.partialResult
        val now = SystemClock.elapsedRealtime()
        if (now < cooldownUntil) return null
        val o = try { JSONObject(json) } catch (e: Exception) { return null }
        val text = (if (final) o.optString("text") else o.optString("partial")).lowercase()
        if (text.isBlank()) return null
        lastHeard = text
        val words = text.split(' ', '\n').filter { it.isNotBlank() }
        val hit = when {
            words.any { it in NOVA || it in IRIS || (it.startsWith("iri") && it.length <= 6) } -> "Nova"
            words.any { it in ADAM || it.startsWith("adam") } -> "Adam"
            else -> null
        }
        if (hit != null) {
            cooldownUntil = now + 2500
            r.reset()
        }
        return hit
    }

    fun reset() {
        try {
            rec?.reset()
        } catch (_: Exception) {
        }
        cooldownUntil = SystemClock.elapsedRealtime() + 1500
    }

    fun close() {
        try {
            rec?.close()
            model?.close()
        } catch (_: Exception) {
        }
        rec = null
        model = null
    }

    companion object {
        private val NOVA = setOf("nova", "novas", "nowa", "no va")
        private val IRIS = setOf("iris", "irish", "irises", "ires", "iras", "ireas", "eris", "aris", "iriss", "irus")
        private val ADAM = setOf("adam", "adams", "aadam", "adem", "adom", "adum", "edam")
        private const val GRAMMAR = "[\"nova\", \"novas\", \"iris\", \"irish\", \"adam\", \"adams\", \"[unk]\"]"
    }
}
