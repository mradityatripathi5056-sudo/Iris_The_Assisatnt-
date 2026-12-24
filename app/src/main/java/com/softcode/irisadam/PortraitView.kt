package com.softcode.irisadam

import android.content.Context
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.view.Surface
import android.view.TextureView
import android.view.View
import android.view.ViewOutlineProvider
import android.widget.FrameLayout
import android.widget.ImageView
import java.io.File
import kotlin.math.sin

/**
 * Nova / Adam on screen. Uses what the user picked: a photo, and optionally two short videos
 * (one while idle, one while talking). Falls back to the built-in animated character.
 */
class PortraitView(ctx: Context, private val radiusDp: Float = 16f) : FrameLayout(ctx) {

    private val d = resources.displayMetrics.density
    private val image = ImageView(ctx).apply { scaleType = ImageView.ScaleType.CENTER_CROP }
    private val drawn = AvatarView(ctx)
    private val idle = Clip(ctx)
    private val talk = Clip(ctx)
    private val overlay = Overlay(ctx)
    private var hasImage = false

    var persona: String = "Nova"
        set(v) {
            field = v
            drawn.persona = v
            load()
        }

    init {
        clipToOutline = true
        outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(view: View, outline: Outline) {
                outline.setRoundRect(0, 0, view.width, view.height, radiusDp * d)
            }
        }
        setBackgroundColor(Theme.card2)
        val mp = LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT)
        addView(drawn, mp)
        addView(image, LayoutParams(mp))
        addView(idle, LayoutParams(mp))
        addView(talk, LayoutParams(mp))
        addView(overlay, LayoutParams(mp))
        load()
    }

    /** Reloads the picked media for the current persona. */
    fun load() {
        val dir = Avatar.dir(context)
        val img = File(dir, "${persona}_img").takeIf { it.exists() }
            ?: File(dir, "Iris_img").takeIf { persona == "Nova" && it.exists() }
            ?: File(dir, "${persona}_img")
        hasImage = img.exists()
        if (hasImage) {
            val opts = BitmapFactory.Options().apply { inSampleSize = 2 }
            image.setImageBitmap(BitmapFactory.decodeFile(img.path, opts) ?: BitmapFactory.decodeFile(img.path))
        } else {
            image.setImageDrawable(null)
        }
        image.visibility = if (hasImage) View.VISIBLE else View.GONE
        drawn.visibility = if (hasImage) View.GONE else View.VISIBLE
        idle.setFile(File(dir, "${persona}_idle").takeIf { it.exists() }
            ?: File(dir, "Iris_idle").takeIf { persona == "Nova" && it.exists() })
        talk.setFile(File(dir, "${persona}_talk").takeIf { it.exists() }
            ?: File(dir, "Iris_talk").takeIf { persona == "Nova" && it.exists() })
        talk.alpha = 0f
    }

    /** Draws on top: gentle breathing for photos, switches idle/talk videos, and a thin voice line. */
    private inner class Overlay(ctx: Context) : View(ctx) {
        private val bar = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND }
        private val shade = Paint()
        private var t = 0f
        private var lvl = 0f

        override fun onDraw(c: Canvas) {
            t += 0.016f
            val speaking = Now.state == Now.State.SPEAKING
            val listening = Now.state == Now.State.LISTENING
            lvl += ((if (speaking) Now.level else 0f) - lvl) * 0.3f

            // photo: slow breathing, a little lift while talking
            if (hasImage && !idle.active) {
                val s = 1.0f + 0.012f * sin(t * 1.6f) + lvl * 0.025f
                image.scaleX = s
                image.scaleY = s
                image.translationY = -lvl * 4f * d
            }
            // videos: crossfade to the talking clip while speaking
            if (talk.active) {
                val want = if (speaking) 1f else 0f
                talk.alpha += (want - talk.alpha) * 0.25f
            }

            // soft bottom shade so the voice line reads on any picture
            val w = width.toFloat()
            val h = height.toFloat()
            shade.shader = android.graphics.LinearGradient(0f, h * 0.7f, 0f, h, Color.TRANSPARENT, Color.argb(150, 0, 0, 0), android.graphics.Shader.TileMode.CLAMP)
            c.drawRect(0f, h * 0.7f, w, h, shade)

            // voice line: five short bars
            val color = if (persona == "Adam") Theme.adam else Theme.iris
            bar.color = if (speaking || listening) color else Color.argb(120, 238, 235, 230)
            bar.strokeWidth = 2.2f * d
            val cx = w / 2f
            val cy = h - 12f * d
            val gap = 5f * d
            for (i in 0..4) {
                val base = floatArrayOf(0.4f, 0.7f, 1f, 0.7f, 0.4f)[i]
                val amp = when {
                    speaking -> 0.35f + (0.3f + lvl * 1.6f) * kotlin.math.abs(sin(t * 12f + i * 1.3f))
                    listening -> 0.5f + 0.25f * kotlin.math.abs(sin(t * 3f + i))
                    else -> 0.35f
                }
                val hh = (5f * d * base * amp).coerceAtMost(7f * d)
                val x = cx + (i - 2) * gap
                c.drawLine(x, cy - hh, x, cy + hh, bar)
            }
            postInvalidateOnAnimation()
        }
    }

    /** A muted, looping video that fills the frame (center crop). */
    private class Clip(ctx: Context) : TextureView(ctx), TextureView.SurfaceTextureListener {
        private var file: File? = null
        private var player: MediaPlayer? = null
        private var surface: Surface? = null
        val active: Boolean get() = player != null

        init {
            surfaceTextureListener = this
            visibility = View.GONE
        }

        fun setFile(f: File?) {
            if (f?.path == file?.path && (f == null || player != null)) return
            file = f
            stop()
            visibility = if (f == null) View.GONE else View.VISIBLE
            if (f != null && isAvailable) start()
        }

        private fun start() {
            val f = file ?: return
            val st = surfaceTexture ?: return
            try {
                val s = Surface(st)
                surface = s
                val mp = MediaPlayer()
                mp.setDataSource(f.path)
                mp.setSurface(s)
                mp.isLooping = true
                mp.setVolume(0f, 0f)
                mp.setOnVideoSizeChangedListener { _, vw, vh -> crop(vw, vh) }
                mp.setOnPreparedListener { it.start() }
                mp.prepareAsync()
                player = mp
            } catch (e: Exception) {
                EventLog.add("Avatar video nahi chala: ${e.message}")
                stop()
            }
        }

        private fun crop(vw: Int, vh: Int) {
            if (vw == 0 || vh == 0 || width == 0 || height == 0) return
            val s = maxOf(width.toFloat() / vw, height.toFloat() / vh)
            val m = Matrix()
            m.setScale(vw * s / width, vh * s / height, width / 2f, height / 2f)
            setTransform(m)
        }

        private fun stop() {
            try {
                player?.release()
            } catch (_: Exception) {
            }
            player = null
            surface?.release()
            surface = null
        }

        override fun onSurfaceTextureAvailable(st: SurfaceTexture, w: Int, h: Int) = start()
        override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, w: Int, h: Int) {}
        override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
            stop()
            return true
        }
        override fun onSurfaceTextureUpdated(st: SurfaceTexture) {}
    }
}

/** Where the picked avatar photo and videos are kept. */
object Avatar {
    fun dir(ctx: Context): File = File(ctx.filesDir, "avatar").apply { mkdirs() }

    /** Copies a picked file in; kind = img, idle or talk. */
    fun save(ctx: Context, persona: String, kind: String, uri: android.net.Uri): Boolean = try {
        val out = File(dir(ctx), "${persona}_$kind")
        ctx.contentResolver.openInputStream(uri)?.use { i -> out.outputStream().use { i.copyTo(it) } } != null
    } catch (e: Exception) {
        false
    }

    fun clear(ctx: Context, persona: String) {
        listOf("img", "idle", "talk").forEach { File(dir(ctx), "${persona}_$it").delete() }
    }
}
