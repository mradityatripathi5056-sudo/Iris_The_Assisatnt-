package com.softcode.irisadam

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.provider.Settings
import java.io.File
import java.io.PrintWriter
import java.io.StringWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Starts first in the app's process: records crashes so they can be shown in the app afterwards. */
class IrisApp : Application() {
    override fun onCreate() {
        super.onCreate()
        Diag.init(this)
    }
}

/** A small history file that survives crashes and restarts: crashes, accessibility on/off, service start/stop. */
object Diag {
    private var dir: File? = null

    fun init(ctx: Context) {
        val d = ctx.filesDir
        dir = d
        val prev = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { t, e ->
            try {
                val sw = StringWriter()
                e.printStackTrace(PrintWriter(sw))
                note("CRASH (${t.name}): " + sw.toString().take(2500))
                File(d, "crash_pending").writeText(sw.toString().lineSequence().take(4).joinToString(" | "))
            } catch (_: Throwable) {
            }
            prev?.uncaughtException(t, e)
        }
    }

    @Synchronized
    fun note(text: String) {
        val d = dir ?: return
        try {
            val f = File(d, "diag.txt")
            val time = SimpleDateFormat("d MMM HH:mm:ss", Locale.ENGLISH).format(Date())
            f.appendText("[$time] $text\n")
            if (f.length() > 60_000) f.writeText(f.readText().takeLast(30_000))
        } catch (_: Exception) {
        }
    }

    fun read(): String {
        val d = dir ?: return ""
        return try {
            File(d, "diag.txt").takeIf { it.exists() }?.readText() ?: ""
        } catch (_: Exception) {
            ""
        }
    }

    /** First lines of a crash that has not been shown to the user yet. */
    fun takePendingCrash(): String? {
        val f = File(dir ?: return null, "crash_pending")
        if (!f.exists()) return null
        val t = try { f.readText() } catch (_: Exception) { "" }
        f.delete()
        return t
    }
}

/** Phone control (accessibility) watchdog: tells the user when it is off and, if allowed, turns it back on. */
object A11y {
    const val PERM = "android.permission.WRITE_SECURE_SETTINGS"
    const val ADB = "adb shell pm grant com.softcode.irisadam android.permission.WRITE_SECURE_SETTINGS"

    fun me(ctx: Context) = ComponentName(ctx, PhoneControl::class.java).flattenToString()

    fun canSelfEnable(ctx: Context) = ctx.checkSelfPermission(PERM) == PackageManager.PERMISSION_GRANTED

    /** Turns our accessibility service back on (only possible after the one-time ADB permission). */
    fun selfEnable(ctx: Context): Boolean {
        if (!canSelfEnable(ctx)) return false
        return try {
            val cr = ctx.contentResolver
            val others = (Settings.Secure.getString(cr, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: "")
                .split(':').filter { it.isNotBlank() && !it.startsWith(ctx.packageName + "/") }
            // off first, then on, so a stuck service is started fresh
            Settings.Secure.putString(cr, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES, others.joinToString(":"))
            Thread.sleep(600)
            Settings.Secure.putString(cr, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES, (others + me(ctx)).joinToString(":"))
            Settings.Secure.putInt(cr, Settings.Secure.ACCESSIBILITY_ENABLED, 1)
            true
        } catch (e: Exception) {
            Diag.note("Accessibility khud on nahi hui: ${e.message}")
            false
        }
    }

    fun settingsIntent(ctx: Context): Intent {
        val args = Bundle().apply { putString(":settings:fragment_args_key", me(ctx)) }
        return Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
            .putExtra(":settings:fragment_args_key", me(ctx))
            .putExtra(":settings:show_fragment_args", args)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun notifyOff(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel("iris_remind") == null) {
            nm.createNotificationChannel(NotificationChannel("iris_remind", "Reminders", NotificationManager.IMPORTANCE_HIGH))
        }
        val open = PendingIntent.getActivity(ctx, 9, settingsIntent(ctx), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val text = "Phone control (Accessibility) band ho gaya, isliye Iris screen par kaam nahi kar paayegi. Yahan tap karke 'Iris & Adam phone control' phir se on kariye."
        val n = android.app.Notification.Builder(ctx, "iris_remind")
            .setSmallIcon(R.drawable.ic_notif)
            .setContentTitle("Iris: Accessibility band ho gaya")
            .setContentText(text)
            .setStyle(android.app.Notification.BigTextStyle().bigText(text))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        try {
            nm.notify(78, n)
        } catch (_: SecurityException) {
        }
    }
}
