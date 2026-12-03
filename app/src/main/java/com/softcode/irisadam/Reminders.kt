package com.softcode.irisadam

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import org.json.JSONObject
import java.util.Calendar

/** Reminders and the daily morning brief, kept even after a restart. */
object Reminders {
    const val ACTION_REMIND = "com.softcode.irisadam.REMIND"
    const val ACTION_BRIEF = "com.softcode.irisadam.BRIEF"
    private const val BRIEF_CODE = 990_001

    private fun store(ctx: Context) = Store(ctx, "reminders")

    fun add(ctx: Context, text: String, at: Long): Int {
        val id = ((System.currentTimeMillis() / 1000) % 900_000_000).toInt()
        store(ctx).add(JSONObject().put("id", id).put("text", text).put("at", at))
        schedule(ctx, id, text, at)
        return id
    }

    fun list(ctx: Context): List<JSONObject> {
        val now = System.currentTimeMillis()
        return store(ctx).list().filter { it.optLong("at") > now }.sortedBy { it.optLong("at") }
    }

    fun cancel(ctx: Context, match: String): String? {
        val s = store(ctx)
        val all = s.list()
        val q = match.trim().lowercase()
        val hit = all.firstOrNull { it.optInt("id").toString() == q }
            ?: all.firstOrNull { it.optString("text").lowercase().contains(q) }
            ?: return null
        all.remove(hit)
        s.save(all)
        val am = ctx.getSystemService(AlarmManager::class.java)
        am.cancel(remindPi(ctx, hit.optInt("id"), hit.optString("text")))
        return hit.optString("text")
    }

    fun remove(ctx: Context, id: Int) {
        val s = store(ctx)
        s.save(s.list().filter { it.optInt("id") != id })
    }

    private fun remindPi(ctx: Context, id: Int, text: String): PendingIntent =
        PendingIntent.getBroadcast(
            ctx, id,
            Intent(ctx, ReminderReceiver::class.java).setAction(ACTION_REMIND).putExtra("id", id).putExtra("text", text),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

    private fun setAlarm(ctx: Context, at: Long, pi: PendingIntent) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        try {
            if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
            } else {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
            }
        } catch (e: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        }
    }

    fun schedule(ctx: Context, id: Int, text: String, at: Long) = setAlarm(ctx, at, remindPi(ctx, id, text))

    fun rescheduleAll(ctx: Context) {
        val now = System.currentTimeMillis()
        val s = store(ctx)
        val keep = s.list().filter { it.optLong("at") > now - 60_000 }
        s.save(keep)
        keep.forEach { schedule(ctx, it.optInt("id"), it.optString("text"), maxOf(it.optLong("at"), now + 5_000)) }
        scheduleBrief(ctx)
    }

    fun scheduleBrief(ctx: Context) {
        val pi = PendingIntent.getBroadcast(
            ctx, BRIEF_CODE, Intent(ctx, ReminderReceiver::class.java).setAction(ACTION_BRIEF),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val am = ctx.getSystemService(AlarmManager::class.java)
        am.cancel(pi)
        val t = Prefs(ctx).briefTime
        val parts = t.split(":")
        if (parts.size != 2) return
        val h = parts[0].toIntOrNull() ?: return
        val m = parts[1].toIntOrNull() ?: return
        val c = Calendar.getInstance()
        c.set(Calendar.HOUR_OF_DAY, h)
        c.set(Calendar.MINUTE, m)
        c.set(Calendar.SECOND, 0)
        if (c.timeInMillis <= System.currentTimeMillis() + 10_000) c.add(Calendar.DAY_OF_YEAR, 1)
        setAlarm(ctx, c.timeInMillis, pi)
    }

    /** "Iris band hai" notification; tapping it starts listening again (allowed from a notification tap). */
    fun startPrompt(ctx: Context, text: String) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel("iris_remind") == null) {
            nm.createNotificationChannel(NotificationChannel("iris_remind", "Reminders", NotificationManager.IMPORTANCE_HIGH))
        }
        val start = PendingIntent.getForegroundService(
            ctx, 7, Intent(ctx, AssistantService::class.java).setAction(AssistantService.ACTION_START),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val n = android.app.Notification.Builder(ctx, "iris_remind")
            .setSmallIcon(R.drawable.ic_notif)
            .setContentTitle("Iris abhi nahi sun rahi")
            .setContentText(text)
            .setStyle(android.app.Notification.BigTextStyle().bigText(text))
            .setContentIntent(start)
            .addAction(android.app.Notification.Action.Builder(null, "Chalu karo", start).build())
            .setAutoCancel(true)
            .build()
        try {
            nm.notify(START_PROMPT_ID, n)
        } catch (_: SecurityException) {
        }
    }

    const val START_PROMPT_ID = 77

    fun clearStartPrompt(ctx: Context) {
        try {
            ctx.getSystemService(NotificationManager::class.java).cancel(START_PROMPT_ID)
        } catch (_: Exception) {
        }
    }

    fun notify(ctx: Context, title: String, text: String) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel("iris_remind") == null) {
            nm.createNotificationChannel(NotificationChannel("iris_remind", "Reminders", NotificationManager.IMPORTANCE_HIGH))
        }
        val open = PendingIntent.getActivity(ctx, 0, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val n = android.app.Notification.Builder(ctx, "iris_remind")
            .setSmallIcon(R.drawable.ic_notif)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(android.app.Notification.BigTextStyle().bigText(text))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        try {
            nm.notify((System.currentTimeMillis() % 100000).toInt() + 100, n)
        } catch (_: SecurityException) {
        }
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        when (intent.action) {
            Reminders.ACTION_REMIND -> {
                val id = intent.getIntExtra("id", 0)
                val text = intent.getStringExtra("text").orEmpty()
                Reminders.remove(ctx, id)
                Reminders.notify(ctx, "Iris: yaad dilana", text)
                EventLog.add("Reminder: $text")
                AssistantService.instance?.event(
                    "[EVENT: REMINDER] User ne ye yaad dilane ko kaha tha: \"$text\". Ab pyaar se, natural tareeke se yaad dilao.",
                    urgent = true
                )
            }
            Reminders.ACTION_BRIEF -> {
                Reminders.scheduleBrief(ctx)
                AssistantService.instance?.event(
                    "[EVENT: MORNING BRIEF] Good morning bolo, daily_brief tool chalao aur Google Search se aaj ka mausam dekh kar " +
                        "chhota sa subah ka brief do (30 second se kam).",
                    urgent = true
                )
            }
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED -> {
                Reminders.rescheduleAll(ctx)
                if (Prefs(ctx).wantOn) Reminders.startPrompt(ctx, "Phone restart / app update ke baad Iris ruk gayi hai. Yahan tap kariye, Iris phir se sunne lagegi.")
            }
        }
    }
}
