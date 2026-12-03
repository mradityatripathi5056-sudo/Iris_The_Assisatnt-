package com.softcode.irisadam

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import kotlin.math.sin

/** Small animated circle on screen while Iris/Adam is listening or talking. Tap it to stop. */
class Orb(private val app: Context, private val onTap: () -> Unit) {
    enum class State { CONNECTING, LISTENING, SPEAKING }

    private val main = Handler(Looper.getMainLooper())
    private var view: OrbView? = null
    private var wm: WindowManager? = null

    fun show(color: Int) = main.post {
        if (view != null) return@post
        val pc = PhoneControl.instance
        val ctx: Context
        val type: Int
        if (pc != null) {
            ctx = pc
            type = WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY
        } else if (Settings.canDrawOverlays(app)) {
            ctx = app
            type = WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            return@post
        }
        try {
            val m = ctx.getSystemService(WindowManager::class.java)
            val v = OrbView(ctx, color)
            val size = (120 * ctx.resources.displayMetrics.density).toInt()
            val lp = WindowManager.LayoutParams(
                size, size, type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            )
            lp.gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            lp.y = (70 * ctx.resources.displayMetrics.density).toInt()
            v.setOnClickListener { onTap() }
            m.addView(v, lp)
            view = v
            wm = m
        } catch (e: Exception) {
            EventLog.add("Orb nahi dikha: ${e.message}")
        }
    }

    fun hide() = main.post {
        val v = view ?: return@post
        try {
            wm?.removeView(v)
        } catch (_: Exception) {
        }
        view = null
        wm = null
    }

    fun state(s: State) {
        view?.state = s
    }

    fun level(l: Float) {
        view?.target = l
    }

    private class OrbView(ctx: Context, private val color: Int) : View(ctx) {
        @Volatile var state = State.CONNECTING
        @Volatile var target = 0f
        private var level = 0f
        private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
        private val start = SystemClock.elapsedRealtime()

        override fun onDraw(c: Canvas) {
            super.onDraw(c)
            val t = (SystemClock.elapsedRealtime() - start) / 1000f
            level += (target - level) * 0.25f
            target *= 0.92f
            val cx = width / 2f
            val cy = height / 2f
            val r = minOf(width, height) / 2f
            val pulse = when (state) {
                State.CONNECTING -> 0.08f * sin(t * 6f)
                State.LISTENING -> 0.05f * sin(t * 2.2f) + level * 0.35f
                State.SPEAKING -> level * 0.45f + 0.03f * sin(t * 9f)
            }
            val alphaBase = if (state == State.CONNECTING) 90 else 150
            fill.color = color
            fill.alpha = alphaBase / 3
            c.drawCircle(cx, cy, r * (0.78f + pulse).coerceAtMost(0.98f), fill)
            fill.alpha = alphaBase
            c.drawCircle(cx, cy, r * (0.48f + pulse * 0.6f), fill)
            ring.color = color
            ring.alpha = 220
            ring.strokeWidth = r * 0.05f
            c.drawCircle(cx, cy, r * 0.62f, ring)
            if (Build.VERSION.SDK_INT >= 16) postInvalidateOnAnimation()
        }
    }

    companion object {
        /** Loudness of 16-bit PCM, 0..1. */
        fun rms(buf: ByteArray, n: Int): Float {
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
            return (Math.sqrt(sum / count) / 6000.0).toFloat().coerceIn(0f, 1f)
        }
    }
}
