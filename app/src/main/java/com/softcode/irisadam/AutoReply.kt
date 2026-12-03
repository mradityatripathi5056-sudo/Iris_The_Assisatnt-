package com.softcode.irisadam

import android.content.Context

/** Busy / driving mode: one automatic WhatsApp reply per person per 30 minutes, never in groups. */
object AutoReply {
    fun check(ctx: Context, c: WhatsHub.Convo) {
        val prefs = Prefs(ctx)
        if (!prefs.busyOn || c.group) return
        val now = System.currentTimeMillis()
        if (now - c.lastAuto < 30 * 60_000L) return
        c.lastAuto = now
        val who = if (prefs.userName.isBlank()) "assistant" else "${prefs.userName} ki assistant"
        val msg = prefs.busyMsg.ifBlank { "Abhi busy hoon, thodi der mein baat karta hoon." } + "\n- Iris ($who)"
        if (WhatsHub.reply(ctx, c, msg)) EventLog.add("Busy auto-reply bheja: ${c.name}")
    }
}
