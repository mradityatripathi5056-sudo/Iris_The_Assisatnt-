package com.softcode.irisadam

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Tiny JSON list kept on the phone (notes, memory, reminders). */
class Store(ctx: Context, name: String) {
    private val p = ctx.getSharedPreferences("store_$name", Context.MODE_PRIVATE)

    @Synchronized
    fun list(): MutableList<JSONObject> {
        val a = try { JSONArray(p.getString("items", "[]")) } catch (e: Exception) { JSONArray() }
        val out = ArrayList<JSONObject>()
        for (i in 0 until a.length()) a.optJSONObject(i)?.let { out.add(it) }
        return out
    }

    @Synchronized
    fun save(items: List<JSONObject>) {
        val a = JSONArray()
        items.forEach { a.put(it) }
        p.edit().putString("items", a.toString()).apply()
    }

    @Synchronized
    fun add(o: JSONObject) {
        val l = list()
        l.add(o)
        save(l)
    }
}
