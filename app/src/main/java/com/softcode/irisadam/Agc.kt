package com.softcode.irisadam

import kotlin.math.sqrt

/**
 * Automatic mic gain: makes soft or far-away speech louder before the wake word and Gemini hear it,
 * without blowing up silence or clipping loud speech.
 */
class Agc(private val maxGain: Float) {
    private var gain = 1f

    /** Changes the 16-bit PCM in place. Returns the loudness after gain, 0..1. */
    fun process(buf: ByteArray, n: Int): Float {
        var sum = 0.0
        var count = 0
        var i = 0
        while (i + 1 < n) {
            val s = ((buf[i + 1].toInt() shl 8) or (buf[i].toInt() and 0xff)).toShort().toDouble()
            sum += s * s
            count++
            i += 2
        }
        if (count == 0) return 0f
        val rms = sqrt(sum / count).toFloat()
        // only raise the gain when there is something like speech, not for room noise
        if (rms > 90f) {
            val want = (2600f / rms).coerceIn(1f, maxGain)
            gain = if (want < gain) want else gain + (want - gain) * 0.08f
        }
        if (gain > 1.01f) {
            i = 0
            while (i + 1 < n) {
                val s = ((buf[i + 1].toInt() shl 8) or (buf[i].toInt() and 0xff)).toShort()
                var v = s * gain
                // soft limiter
                if (v > 30000f) v = 30000f + (v - 30000f) * 0.1f
                if (v < -30000f) v = -30000f + (v + 30000f) * 0.1f
                val o = v.toInt().coerceIn(-32768, 32767)
                buf[i] = (o and 0xff).toByte()
                buf[i + 1] = ((o shr 8) and 0xff).toByte()
                i += 2
            }
        }
        return (rms * gain / 6000f).coerceIn(0f, 1f)
    }
}
