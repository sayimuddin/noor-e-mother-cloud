package com.nooremother.nativebridge

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

object MedicineAlarmStore {
    private const val PREF = "noor_medicine_alarms"
    private const val KEY = "items"
    data class Item(val id: Int, val name: String, val dose: String, val triggerAt: Long, val active: Boolean = true)
    fun all(context: Context): List<Item> {
        val raw = context.getSharedPreferences(PREF, Context.MODE_PRIVATE).getString(KEY, "[]") ?: "[]"
        val a = JSONArray(raw); val out = mutableListOf<Item>()
        for (i in 0 until a.length()) { val o=a.getJSONObject(i); out += Item(o.getInt("id"),o.getString("name"),o.optString("dose"),o.getLong("triggerAt"),o.optBoolean("active",true)) }
        return out
    }
    fun put(context: Context, item: Item) {
        val list = all(context).filterNot { it.id == item.id }.toMutableList(); list += item
        val a=JSONArray(); list.forEach { x -> a.put(JSONObject().put("id",x.id).put("name",x.name).put("dose",x.dose).put("triggerAt",x.triggerAt).put("active",x.active)) }
        context.getSharedPreferences(PREF,Context.MODE_PRIVATE).edit().putString(KEY,a.toString()).apply()
    }
    fun deactivate(context: Context, id: Int) {
        val item = all(context).firstOrNull { it.id == id } ?: return
        put(context, item.copy(active = false))
    }
}
