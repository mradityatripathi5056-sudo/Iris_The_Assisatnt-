package com.softcode.irisadam

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Shader
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.LayerDrawable
import kotlin.random.Random

/** App colours: deep navy-black, cyan accent (Jarvis-style), pale blue ink. */
object Theme {
    val bg = Color.parseColor("#070B12")
    val card = Color.parseColor("#111A28")
    val card2 = Color.parseColor("#162233")
    val line = Color.parseColor("#22334A")
    val ink = Color.parseColor("#EAF2FF")
    val muted = Color.parseColor("#9DB0C6")
    val accent = Color.parseColor("#22D3EE")
    val cyan = Color.parseColor("#22D3EE")
    val good = Color.parseColor("#34D399")
    val bad = Color.parseColor("#FB7185")
    val iris = Color.parseColor("#22D3EE")
    val adam = Color.parseColor("#60A5FA")
    /** Text/icons sitting on a filled accent surface. */
    val onAccent = Color.parseColor("#04202B")
    /** Thinking / connecting status dot. */
    val amber = Color.parseColor("#FBBF24")
    /** User chat bubble fill and stroke. */
    val bubbleMe = Color.parseColor("#0E2A38")
    val bubbleMeLine = Color.parseColor("#1E4A5F")

    /** Background with a soft film-grain texture. */
    fun textured(ctx: Context, base: Int = bg): Drawable {
        val n = 160
        val bmp = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888)
        val r = Random(7)
        val px = IntArray(n * n) {
            val v = r.nextInt(256)
            val a = r.nextInt(4, 11)
            Color.argb(a, v, v, v)
        }
        bmp.setPixels(px, 0, n, 0, 0, n, n)
        val grain = BitmapDrawable(ctx.resources, bmp).apply { setTileModeXY(Shader.TileMode.REPEAT, Shader.TileMode.REPEAT) }
        return LayerDrawable(arrayOf(ColorDrawable(base), grain))
    }
}
