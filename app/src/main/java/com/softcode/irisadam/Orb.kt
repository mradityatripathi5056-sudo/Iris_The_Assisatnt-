package com.softcode.irisadam

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RectF
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import kotlin.math.abs
import kotlin.math.sin

/**
 * Side button docked to the right edge of the screen while Iris is on.
 * Glows when Iris/Adam is listening or talking. Tap = start talking (or stop). Drag up/down to move it.
 */
class Orb(private val app: Context, private val onTap: () -> Unit) {
    enum class State { IDLE, CONNECTING, LISTENING, SPEAKING }

    private val main = Handler(Looper.getMainLooper())
    private var view: EdgeView? = null
    private var wm: WindowManager? = null
    private var lp: WindowManager.LayoutParams? = null
    private val prefs = app.getSharedPreferences("orb", Context.MODE_PRIVATE)
    @Volatile private var color = Theme.iris
    @Volatile private var cur = State.IDLE

    val showing: Boolean get() = view != null

    @SuppressLint("ClickableViewAccessibility")
    fun show(c: Int = color) = main.post {
        color = c
        view?.let {
            it.color = c
            return@post
        }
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
            val d = ctx.resources.displayMetrics.density
            val m = ctx.getSystemService(WindowManager::class.java)
            val v = EdgeView(ctx, c)
            v.state = cur
            val p = WindowManager.LayoutParams(
                (64 * d).toInt(), (84 * d).toInt(), type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT
            )
            p.gravity = Gravity.TOP or Gravity.END
            p.x = 0
            p.y = prefs.getInt("y", (ctx.resources.displayMetrics.heightPixels * 0.42f).toInt())
            var downY = 0f
            var startY = 0
            var dragging = false
            v.setOnTouchListener { _, e ->
                when (e.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        downY = e.rawY
                        startY = p.y
                        dragging = false
                        v.down = true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dy = e.rawY - downY
                        if (!dragging && abs(dy) > 12 * d) dragging = true
                        if (dragging) {
                            p.y = (startY + dy).toInt().coerceIn(0, ctx.resources.displayMetrics.heightPixels - (84 * d).toInt())
                            try { m.updateViewLayout(v, p) } catch (_: Exception) {}
                        }
                    }
                    MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                        v.down = false
                        if (dragging) prefs.edit().putInt("y", p.y).apply()
                        else if (e.actionMasked == MotionEvent.ACTION_UP) onTap()
                    }
                }
                true
            }
            m.addView(v, p)
            view = v
            wm = m
            lp = p
        } catch (e: Exception) {
            EventLog.add("Side button nahi dikha: ${e.message}")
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
        lp = null
    }

    fun state(s: State) {
        cur = s
        view?.state = s
        view?.postInvalidate()
    }

    fun level(l: Float) {
        view?.let { if (l > it.target) it.target = l }
    }

    fun color(c: Int) {
        color = c
        view?.color = c
    }

    private class EdgeView(ctx: Context, @Volatile var color: Int) : View(ctx) {
        @Volatile var state = State.IDLE
        @Volatile var target = 0f
        @Volatile var down = false
        private var level = 0f
        private var glow = 0f
        private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
        private val bar = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND }
        private val path = Path()
        private val rect = RectF()
        private val t0 = SystemClock.elapsedRealtime()

        init {
            setLayerType(LAYER_TYPE_SOFTWARE, null)
        }

        private fun a(c: Int, alpha: Int) = Color.argb(alpha.coerceIn(0, 255), Color.red(c), Color.green(c), Color.blue(c))

        override fun onDraw(c: Canvas) {
            super.onDraw(c)
            val w = width.toFloat()
            val h = height.toFloat()
            if (w < 10f) return
            val t = (SystemClock.elapsedRealtime() - t0) / 1000f
            val d = resources.displayMetrics.density
            level += (target - level) * 0.3f
            target *= 0.9f
            val active = state != State.IDLE
            val want = when (state) {
                State.IDLE -> 0f
                State.CONNECTING -> 0.5f + 0.3f * sin(t * 7f)
                State.LISTENING -> 0.75f + 0.2f * sin(t * 2.5f) + level * 0.4f
                State.SPEAKING -> 0.85f + level * 0.6f
            }
            glow += (want - glow) * 0.15f

            // pill docked to the right edge, rounded on the left side
            val pillW = 46f * d
            val left = w - pillW
            val r = (h - 12f * d) / 2f
            val top = 6f * d
            path.reset()
            path.moveTo(w, top)
            path.lineTo(left + r, top)
            rect.set(left, top, left + 2 * r, top + 2 * r)
            path.arcTo(rect, 270f, -180f)
            path.lineTo(w, top + 2 * r)
            path.close()

            if (glow > 0.02f) {
                fill.color = a(color, (90 * glow).toInt())
                fill.setShadowLayer((10f + 10f * glow) * d, 0f, 0f, a(color, (230 * glow).coerceAtMost(255f).toInt()))
                c.drawPath(path, fill)
                fill.clearShadowLayer()
            }
            fill.color = if (down) Color.parseColor("#2A2858") else Color.parseColor("#15162E")
            fill.alpha = 235
            c.drawPath(path, fill)
            line.color = a(color, if (active) 255 else 120)
            line.strokeWidth = (if (active) 2f else 1.2f) * d
            c.drawPath(path, line)

            // circle + waveform icon
            val cx = left + r + 3f * d
            val cy = top + r
            line.strokeWidth = 1.6f * d
            line.color = a(color, if (active) 255 else 150)
            c.drawCircle(cx, cy, 13f * d, line)
            bar.color = a(color, if (active) 255 else 170)
            bar.strokeWidth = 2.4f * d
            val heights = floatArrayOf(0.35f, 0.65f, 1f, 0.65f, 0.35f)
            for (i in heights.indices) {
                val x = cx + (i - 2) * 4.2f * d
                val wob = when (state) {
                    State.IDLE -> 1f
                    State.CONNECTING -> 0.6f + 0.4f * abs(sin(t * 6f + i))
                    State.LISTENING -> 0.7f + 0.3f * abs(sin(t * 3f + i)) + level
                    State.SPEAKING -> 0.4f + (0.4f + level * 1.4f) * abs(sin(t * 14f + i * 1.3f))
                }
                val hh = (6.5f * d * heights[i] * wob).coerceAtMost(9.5f * d)
                c.drawLine(x, cy - hh, x, cy + hh, bar)
            }
            if (active || down) postInvalidateOnAnimation() else postInvalidateDelayed(500)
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
