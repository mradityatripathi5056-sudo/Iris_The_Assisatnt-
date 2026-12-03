package com.softcode.irisadam

/** Keeps the last few seconds of microphone audio, so words said right after the name are not lost. */
class RingBuffer(private val cap: Int) {
    private val b = ByteArray(cap)
    private var pos = 0
    private var filled = 0

    @Synchronized
    fun write(src: ByteArray, n: Int) {
        for (i in 0 until n) {
            b[pos] = src[i]
            pos = (pos + 1) % cap
        }
        filled = minOf(cap, filled + n)
    }

    @Synchronized
    fun last(want: Int): ByteArray {
        var n = minOf(want, filled)
        n -= n % 2
        val out = ByteArray(n)
        val start = (pos - n + cap) % cap
        for (i in 0 until n) out[i] = b[(start + i) % cap]
        return out
    }

    @Synchronized
    fun clear() {
        pos = 0
        filled = 0
    }
}
