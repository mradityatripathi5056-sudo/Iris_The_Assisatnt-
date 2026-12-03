package com.softcode.irisadam

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit

/** Plays Gemini's 24 kHz voice. Can be cut off instantly when the user interrupts. */
class AudioOut(private val usage: Int = AudioAttributes.USAGE_VOICE_COMMUNICATION) {
    private val rate = 24000
    private val queue = LinkedBlockingQueue<ByteArray>()
    private val track: AudioTrack
    @Volatile private var running = true
    @Volatile private var framesWritten = 0L
    private val thread: Thread

    init {
        val min = AudioTrack.getMinBufferSize(rate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
        track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(usage)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(rate)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .build()
            )
            .setBufferSizeInBytes(maxOf(min * 4, rate))
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()
        track.play()
        thread = Thread({ loop() }, "iris-audio-out").apply { start() }
    }

    private fun loop() {
        try {
            while (running) {
                val b = try {
                    queue.poll(200, TimeUnit.MILLISECONDS)
                } catch (e: InterruptedException) {
                    null
                } ?: continue
                if (!running) break
                val n = try {
                    track.write(b, 0, b.size)
                } catch (e: Exception) {
                    break
                }
                if (n > 0) framesWritten += (n / 2).toLong()
            }
        } finally {
            // the player is freed only here, on its own thread, never while it is writing
            try {
                track.stop()
            } catch (_: Exception) {
            }
            try {
                track.release()
            } catch (_: Exception) {
            }
        }
    }

    fun play(pcm: ByteArray) {
        if (running) queue.offer(pcm)
        Now.level = maxOf(Now.level, Orb.rms(pcm, pcm.size))
    }

    /** User started talking over the assistant: drop whatever is left. */
    fun interrupt() {
        queue.clear()
        try {
            track.pause()
            track.flush()
            framesWritten = 0
            track.play()
        } catch (_: Exception) {
        }
    }

    fun isSpeaking(): Boolean {
        if (queue.isNotEmpty()) return true
        val head = try { track.playbackHeadPosition.toLong() and 0xffffffffL } catch (e: Exception) { framesWritten }
        return framesWritten - head > rate / 20
    }

    fun release() {
        running = false
        queue.clear()
        try {
            track.pause() // wakes up a write that is waiting
            track.flush()
        } catch (_: Exception) {
        }
        thread.interrupt()
    }
}
