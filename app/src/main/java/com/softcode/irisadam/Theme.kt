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

/** App colours: warm graphite with a fine grain, ink off-white, one vermilion accent and a slate blue. */
object Theme {
    val bg = Color.parseColor("#131314")
    val card = Color.parseColor("#1B1B1E")
    val card2 = Color.parseColor("#26262A")
    val line = Color.parseColor("#2F2F34")
    val ink = Color.parseColor("#EEEBE6")
    val muted = Color.parseColor("#8F8B85")
    val accent = Color.parseColor("#D64B3C")
    val cyan = Color.parseColor("#8295B5")
    val good = Color.parseColor("#7CBF94")
    val bad = Color.parseColor("#E0675A")
    val iris = Color.parseColor("#D64B3C")
    val adam = Color.parseColor("#6F8FC7")

    /** Background with a soft film-grain texture. */
    fun textured(ctx: Context, base: Int = bg): Drawable {
        val n = 160
        val bmp = Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888)
        val r = Random(7)
        val px = IntArray(n * n) {
            val v = r.nextInt(256)
            val a = r.nextInt(10, 26)
            Color.argb(a, v, v, v)
        }
        bmp.setPixels(px, 0, n, 0, 0, n, n)
        val grain = BitmapDrawable(ctx.resources, bmp).apply { setTileModeXY(Shader.TileMode.REPEAT, Shader.TileMode.REPEAT) }
        return LayerDrawable(arrayOf(ColorDrawable(base), grain))
    }
}
