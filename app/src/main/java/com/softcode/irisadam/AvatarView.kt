package com.softcode.irisadam

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.os.SystemClock
import android.view.View
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Original animated character for Iris (and Adam), drawn in code in a neon cyberpunk style.
 * Breathes, blinks, sways, listens with a glow and moves her lips with her voice.
 */
class AvatarView(ctx: Context) : View(ctx) {

    var persona = "Iris"
        set(v) {
            field = v
            invalidate()
        }

    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val s = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val path = Path()
    private val rect = RectF()
    private val t0 = SystemClock.elapsedRealtime()
    private var nextBlink = 2.5f
    private var blinkStart = -10f
    private var mouth = 0f

    private val skin = Color.parseColor("#D9A27C")
    private val skinShade = Color.parseColor("#B9805E")
    private val hairIris = Color.parseColor("#1A1430")
    private val hairAdam = Color.parseColor("#17161C")
    private val jacket = Color.parseColor("#2B2457")
    private val cyan = Color.parseColor("#33E6F2")
    private val pink = Color.parseColor("#FF4FB0")
    private val white = Color.parseColor("#F4F1FF")
    private val lip = Color.parseColor("#B8475E")

    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w < 10f || h < 10f) return
        val u = min(w, h) / 100f
        val cx = w / 2f
        val top = (h - 100f * u) / 2f
        val t = (SystemClock.elapsedRealtime() - t0) / 1000f
        val isAdam = persona == "Adam"
        val accent = if (isAdam) Color.parseColor("#4FA3E0") else pink
        val state = Now.state
        Now.level *= 0.86f
        val lv = Now.level
        val speaking = state == Now.State.SPEAKING
        mouth += ((if (speaking) (0.15f + lv * 1.6f).coerceAtMost(1f) * (0.6f + 0.4f * abs(sin(t * 18f))) else 0f) - mouth) * 0.35f

        // blink
        if (t > nextBlink) {
            blinkStart = t
            nextBlink = t + 2.2f + ((t * 7.3f) % 3f)
        }
        val bt = t - blinkStart
        var open = if (bt in 0f..0.16f) abs(bt - 0.08f) / 0.08f else 1f
        if (state == Now.State.SLEEP) open = 0.12f

        // glow behind
        val glowR = 46f * u * (1f + if (state == Now.State.LISTENING) 0.04f * sin(t * 3f) + lv * 0.25f else 0.02f * sin(t * 1.4f))
        p.shader = RadialGradient(cx, top + 50f * u, glowR, intArrayOf(withA(accent, 120), withA(cyan, 40), Color.TRANSPARENT), floatArrayOf(0f, 0.6f, 1f), Shader.TileMode.CLAMP)
        c.drawCircle(cx, top + 50f * u, glowR, p)
        p.shader = null

        // connecting ring
        if (state == Now.State.CONNECTING) {
            s.color = cyan
            s.strokeWidth = 1.2f * u
            val a = (t * 300f) % 360f
            rect.set(cx - 44f * u, top + 6f * u, cx + 44f * u, top + 94f * u)
            c.drawArc(rect, a, 80f, false, s)
            s.color = accent
            c.drawArc(rect, a + 180f, 80f, false, s)
        }

        val breathe = sin(t * 1.6f) * 0.8f * u
        val sway = sin(t * 0.7f) * 1.8f

        // body
        c.save()
        c.translate(0f, breathe * 0.5f)
        path.reset()
        path.moveTo(cx - 40f * u, top + 101f * u)
        path.cubicTo(cx - 38f * u, top + 82f * u, cx - 22f * u, top + 76f * u, cx - 9f * u, top + 74f * u)
        path.lineTo(cx + 9f * u, top + 74f * u)
        path.cubicTo(cx + 22f * u, top + 76f * u, cx + 38f * u, top + 82f * u, cx + 40f * u, top + 101f * u)
        path.close()
        p.shader = LinearGradient(0f, top + 74f * u, 0f, top + 100f * u, jacket, Color.parseColor("#151231"), Shader.TileMode.CLAMP)
        c.drawPath(path, p)
        p.shader = null
        // neon collar lines
        s.strokeWidth = 0.9f * u
        s.color = accent
        c.drawLine(cx - 9f * u, top + 74.5f * u, cx - 3f * u, top + 90f * u, s)
        c.drawLine(cx + 9f * u, top + 74.5f * u, cx + 3f * u, top + 90f * u, s)
        s.color = cyan
        c.drawLine(cx - 30f * u, top + 88f * u, cx - 20f * u, top + 86f * u, s)
        c.restore()

        // neck
        p.color = skinShade
        rect.set(cx - 6.5f * u, top + 58f * u, cx + 6.5f * u, top + 76f * u)
        c.drawRoundRect(rect, 3f * u, 3f * u, p)

        // head group, tilts and bobs
        c.save()
        c.rotate(sway, cx, top + 70f * u)
        c.translate(0f, breathe)

        val hair = if (isAdam) hairAdam else hairIris
        if (!isAdam) {
            // long back hair, gently moving
            val wave = sin(t * 1.2f) * 1.2f * u
            path.reset()
            path.moveTo(cx - 20f * u, top + 24f * u)
            path.cubicTo(cx - 34f * u, top + 34f * u, cx - 30f * u + wave, top + 66f * u, cx - 33f * u + wave, top + 84f * u)
            path.lineTo(cx - 14f * u, top + 80f * u)
            path.lineTo(cx + 14f * u, top + 80f * u)
            path.lineTo(cx + 33f * u - wave, top + 84f * u)
            path.cubicTo(cx + 30f * u - wave, top + 66f * u, cx + 34f * u, top + 34f * u, cx + 20f * u, top + 24f * u)
            path.close()
            p.color = hair
            c.drawPath(path, p)
            s.color = withA(accent, 150)
            s.strokeWidth = 0.7f * u
            path.reset()
            path.moveTo(cx + 24f * u, top + 40f * u)
            path.cubicTo(cx + 29f * u, top + 55f * u, cx + 27f * u - wave, top + 68f * u, cx + 30f * u - wave, top + 80f * u)
            c.drawPath(path, s)
        }

        // face
        p.color = skin
        rect.set(cx - (if (isAdam) 19.5f else 18.5f) * u, top + 22f * u, cx + (if (isAdam) 19.5f else 18.5f) * u, top + 68f * u)
        c.drawOval(rect, p)
        // ears
        rect.set(cx - 21.5f * u, top + 41f * u, cx - 16f * u, top + 51f * u)
        c.drawOval(rect, p)
        rect.set(cx + 16f * u, top + 41f * u, cx + 21.5f * u, top + 51f * u)
        c.drawOval(rect, p)

        if (isAdam) {
            // light beard shadow
            p.color = withA(Color.parseColor("#3A2A24"), 70)
            path.reset()
            path.moveTo(cx - 17f * u, top + 52f * u)
            path.quadTo(cx, top + 74f * u, cx + 17f * u, top + 52f * u)
            path.quadTo(cx, top + 66f * u, cx - 17f * u, top + 52f * u)
            c.drawPath(path, p)
        }

        // blush
        p.color = withA(pink, if (isAdam) 0 else 55)
        c.drawCircle(cx - 11f * u, top + 53f * u, 3.2f * u, p)
        c.drawCircle(cx + 11f * u, top + 53f * u, 3.2f * u, p)

        // eyes
        val eyeY = top + 45f * u
        for (side in listOf(-1f, 1f)) {
            val ex = cx + side * 7.8f * u
            val ry = 3.6f * u * open
            p.color = white
            rect.set(ex - 4.6f * u, eyeY - ry, ex + 4.6f * u, eyeY + ry)
            c.drawOval(rect, p)
            if (open > 0.3f) {
                val look = sin(t * 0.5f) * 0.6f * u
                p.shader = RadialGradient(ex + look, eyeY, 3f * u, intArrayOf(if (isAdam) Color.parseColor("#3D2A1E") else cyan, Color.parseColor("#123E66")), null, Shader.TileMode.CLAMP)
                c.save()
                c.clipRect(ex - 4.6f * u, eyeY - ry, ex + 4.6f * u, eyeY + ry)
                c.drawCircle(ex + look, eyeY, 3f * u, p)
                p.shader = null
                p.color = Color.parseColor("#0B0B16")
                c.drawCircle(ex + look, eyeY, 1.3f * u, p)
                p.color = Color.WHITE
                c.drawCircle(ex + look + 0.9f * u, eyeY - 1.1f * u, 0.75f * u, p)
                c.restore()
            }
            // upper lid line
            s.color = Color.parseColor("#1A1020")
            s.strokeWidth = (if (isAdam) 0.7f else 1.1f) * u
            rect.set(ex - 4.8f * u, eyeY - 3.8f * u * open, ex + 4.8f * u, eyeY + 3.8f * u * open)
            c.drawArc(rect, 190f, 160f, false, s)
            if (!isAdam && open > 0.3f) c.drawLine(ex + side * 4.6f * u, eyeY - 0.6f * u, ex + side * 5.8f * u, eyeY - 2f * u, s)
            // brow
            s.strokeWidth = (if (isAdam) 1.4f else 0.9f) * u
            s.color = hair
            val lift = if (state == Now.State.LISTENING) 0.6f * u else 0f
            c.drawLine(ex - side * 3.5f * u, eyeY - 6.2f * u - lift, ex + side * 3.8f * u, eyeY - 7f * u - lift, s)
        }

        // bindi for Iris
        if (!isAdam) {
            p.color = accent
            c.drawCircle(cx, top + 37.5f * u, 0.9f * u, p)
        }

        // nose
        s.color = skinShade
        s.strokeWidth = 0.8f * u
        c.drawLine(cx + 0.4f * u, top + 49f * u, cx - 0.8f * u, top + 54f * u, s)

        // mouth
        val my = top + 59.5f * u
        if (mouth > 0.06f) {
            p.color = Color.parseColor("#5A1B2A")
            rect.set(cx - 3.6f * u, my - 0.6f * u, cx + 3.6f * u, my + (0.8f + mouth * 3.8f) * u)
            c.drawOval(rect, p)
            p.color = lip
            rect.set(cx - 3.8f * u, my - 1.1f * u, cx + 3.8f * u, my + 0.2f * u)
            c.drawOval(rect, p)
        } else {
            s.color = if (isAdam) Color.parseColor("#7A4A3C") else lip
            s.strokeWidth = 1.1f * u
            rect.set(cx - 3.8f * u, my - 2.5f * u, cx + 3.8f * u, my + 1.2f * u)
            c.drawArc(rect, 20f, 140f, false, s)
        }

        // front hair
        p.color = hair
        path.reset()
        if (isAdam) {
            path.moveTo(cx - 20f * u, top + 40f * u)
            path.cubicTo(cx - 22f * u, top + 18f * u, cx + 22f * u, top + 14f * u, cx + 20.5f * u, top + 40f * u)
            path.cubicTo(cx + 15f * u, top + 28f * u, cx + 4f * u, top + 30f * u, cx - 6f * u, top + 26f * u)
            path.cubicTo(cx - 12f * u, top + 30f * u, cx - 16f * u, top + 32f * u, cx - 20f * u, top + 40f * u)
        } else {
            path.moveTo(cx - 20.5f * u, top + 50f * u)
            path.cubicTo(cx - 24f * u, top + 16f * u, cx + 24f * u, top + 14f * u, cx + 20.5f * u, top + 50f * u)
            path.cubicTo(cx + 18f * u, top + 36f * u, cx + 14f * u, top + 31f * u, cx + 7f * u, top + 29f * u)
            path.cubicTo(cx + 3f * u, top + 34f * u, cx - 4f * u, top + 35f * u, cx - 9f * u, top + 30f * u)
            path.cubicTo(cx - 14f * u, top + 33f * u, cx - 18f * u, top + 38f * u, cx - 20.5f * u, top + 50f * u)
        }
        path.close()
        c.drawPath(path, p)
        s.color = withA(accent, 170)
        s.strokeWidth = 0.6f * u
        path.reset()
        path.moveTo(cx - 12f * u, top + 21f * u)
        path.cubicTo(cx - 4f * u, top + 18f * u, cx + 6f * u, top + 19f * u, cx + 13f * u, top + 23f * u)
        c.drawPath(path, s)

        // headset (neon)
        s.color = Color.parseColor("#2E2A44")
        s.strokeWidth = 2.4f * u
        rect.set(cx - 22f * u, top + 15f * u, cx + 22f * u, top + 62f * u)
        c.drawArc(rect, 195f, 150f, false, s)
        s.color = cyan
        s.strokeWidth = 0.7f * u
        c.drawArc(rect, 200f, 140f, false, s)
        for (side in listOf(-1f, 1f)) {
            val hx = cx + side * 21f * u
            p.color = Color.parseColor("#24203A")
            c.drawCircle(hx, top + 46f * u, 5f * u, p)
            val glowA = (140 + 100 * (if (state == Now.State.LISTENING || speaking) lv else 0.2f)).toInt().coerceIn(0, 255)
            s.color = withA(if (side < 0) cyan else accent, glowA)
            s.strokeWidth = 1.1f * u
            c.drawCircle(hx, top + 46f * u, 3.6f * u, s)
        }
        // mic boom
        s.color = Color.parseColor("#2E2A44")
        s.strokeWidth = 1.1f * u
        path.reset()
        path.moveTo(cx - 21f * u, top + 49f * u)
        path.quadTo(cx - 18f * u, top + 60f * u, cx - 7f * u, top + 61f * u)
        c.drawPath(path, s)
        p.color = if (state == Now.State.LISTENING) cyan else Color.parseColor("#3A3556")
        c.drawCircle(cx - 6.5f * u, top + 61f * u, 1.3f * u, p)

        if (!isAdam) {
            // hoop earring
            s.color = withA(accent, 220)
            s.strokeWidth = 0.6f * u
            c.drawCircle(cx + 19f * u, top + 54f * u, 1.6f * u, s)
        }
        c.restore()

        // listening sound waves
        if (state == Now.State.LISTENING || speaking) {
            s.color = withA(if (speaking) accent else cyan, 170)
            s.strokeWidth = 0.8f * u
            for (k in 0 until 3) {
                val amp = (2f + lv * 10f) * (1f - k * 0.25f)
                val x0 = cx + (34f + k * 4f) * u
                val x1 = cx - (34f + k * 4f) * u
                c.drawLine(x0, top + 50f * u - amp * u * 0.6f, x0, top + 50f * u + amp * u * 0.6f, s)
                c.drawLine(x1, top + 50f * u - amp * u * 0.6f, x1, top + 50f * u + amp * u * 0.6f, s)
            }
        }
        postInvalidateOnAnimation()
    }

    private fun withA(color: Int, a: Int) = Color.argb(a.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))
}

/** Neon cyberpunk room background: grid floor, glowing screens with moving lines. */
class CyberView(ctx: Context) : View(ctx) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val s = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val t0 = SystemClock.elapsedRealtime()
    private val rect = RectF()
    private val path = Path()

    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w < 10f || h < 10f) return
        val t = (SystemClock.elapsedRealtime() - t0) / 1000f
        p.shader = LinearGradient(0f, 0f, 0f, h, intArrayOf(Color.parseColor("#0B0E22"), Color.parseColor("#1C1240"), Color.parseColor("#2A0E3A")), null, Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, w, h, p)
        p.shader = null

        // screens
        val screens = listOf(
            floatArrayOf(0.03f, 0.08f, 0.26f, 0.38f), floatArrayOf(0.74f, 0.06f, 0.97f, 0.34f),
            floatArrayOf(0.05f, 0.44f, 0.22f, 0.64f), floatArrayOf(0.78f, 0.42f, 0.96f, 0.62f)
        )
        screens.forEachIndexed { i, r ->
            val col = if (i % 2 == 0) Color.parseColor("#FF4FB0") else Color.parseColor("#33E6F2")
            rect.set(r[0] * w, r[1] * h, r[2] * w, r[3] * h)
            p.color = Color.argb(46, Color.red(col), Color.green(col), Color.blue(col))
            c.drawRoundRect(rect, 6f, 6f, p)
            s.color = Color.argb(170, Color.red(col), Color.green(col), Color.blue(col))
            s.strokeWidth = 2f
            c.drawRoundRect(rect, 6f, 6f, s)
            // moving waveform
            path.reset()
            val steps = 24
            for (k in 0..steps) {
                val x = rect.left + rect.width() * k / steps
                val y = rect.centerY() + sin(k * 0.7f + t * (2f + i)) * rect.height() * 0.22f * cos(k * 0.21f + t)
                if (k == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            s.strokeWidth = 1.5f
            c.drawPath(path, s)
        }

        // grid floor
        s.strokeWidth = 1.2f
        val horizon = h * 0.7f
        for (k in 0..12) {
            val x = w * k / 12f
            s.color = Color.argb(60, 255, 79, 176)
            c.drawLine(w / 2f + (x - w / 2f) * 0.25f, horizon, x, h, s)
        }
        val shift = (t * 0.25f) % 1f
        for (k in 0..6) {
            val f = ((k + shift) / 6f)
            val y = horizon + (h - horizon) * f * f
            s.color = Color.argb((40 + 80 * f).toInt(), 51, 230, 242)
            c.drawLine(0f, y, w, y, s)
        }
        postInvalidateOnAnimation()
    }
}
