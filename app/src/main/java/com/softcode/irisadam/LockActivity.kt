package com.softcode.irisadam

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

/** Shows Iris over the lock screen while she talks, and asks the user to unlock when a task needs it. */
class LockActivity : Activity() {

    companion object {
        @Volatile var instance: LockActivity? = null
        /** true while Iris unlocks with the PIN herself, so no extra "unlocked" event is sent */
        @Volatile var quiet = false
        const val EXTRA_UNLOCK = "unlock"

        fun locked(ctx: Context): Boolean = ctx.getSystemService(KeyguardManager::class.java).isKeyguardLocked

        fun show(ctx: Context, unlock: Boolean) {
            val i = Intent(ctx, LockActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                .putExtra(EXTRA_UNLOCK, unlock)
            try {
                (PhoneControl.instance ?: ctx).startActivity(i)
            } catch (e: Exception) {
                EventLog.add("Lock screen par Iris nahi dikhi: ${e.message}")
            }
        }

        fun close() {
            instance?.let { a -> a.runOnUiThread { a.finish() } }
        }
    }

    private lateinit var status: TextView
    private val ui = android.os.Handler(android.os.Looper.getMainLooper())
    private val statusListener: (String) -> Unit = { s -> ui.post { status.text = s } }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 27) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        instance = this
        val d = resources.displayMetrics.density
        val root = FrameLayout(this)
        root.addView(CyberView(this), FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        val col = LinearLayout(this)
        col.orientation = LinearLayout.VERTICAL
        col.gravity = Gravity.CENTER_HORIZONTAL
        val av = AvatarView(this)
        av.persona = Now.persona
        col.addView(av, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (340 * d).toInt()))
        status = TextView(this)
        status.text = EventLog.status
        status.textSize = 18f
        status.setTextColor(Theme.cyan)
        status.gravity = Gravity.CENTER
        col.addView(status)
        val b = Button(this)
        b.text = "Unlock karo"
        b.setAllCaps(false)
        b.setTextColor(Theme.bg)
        b.background = GradientDrawable().apply { setColor(Theme.accent); cornerRadius = 8 * d }
        b.setOnClickListener { unlock() }
        val blp = LinearLayout.LayoutParams((220 * d).toInt(), ViewGroup.LayoutParams.WRAP_CONTENT)
        blp.topMargin = (24 * d).toInt()
        col.addView(b, blp)
        val flp = FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.CENTER)
        root.addView(col, flp)
        root.setBackgroundColor(Theme.bg)
        setContentView(root)
        if (intent?.getBooleanExtra(EXTRA_UNLOCK, false) == true) unlock()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        if (intent.getBooleanExtra(EXTRA_UNLOCK, false)) unlock()
    }

    override fun onResume() {
        super.onResume()
        EventLog.listenStatus(statusListener)
        status.text = EventLog.status
    }

    override fun onPause() {
        EventLog.unlistenStatus(statusListener)
        super.onPause()
    }

    fun unlock() {
        getSystemService(KeyguardManager::class.java).requestDismissKeyguard(this, object : KeyguardManager.KeyguardDismissCallback() {
            override fun onDismissSucceeded() {
                EventLog.add("Phone unlock ho gaya")
                if (!quiet) AssistantService.instance?.event("[EVENT] Phone unlock ho gaya. Jo kaam adhoora tha wo ab pura karo.", urgent = true)
                finish()
            }

            override fun onDismissCancelled() {
                EventLog.add("Unlock cancel hua")
            }
        })
    }

    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }
}
