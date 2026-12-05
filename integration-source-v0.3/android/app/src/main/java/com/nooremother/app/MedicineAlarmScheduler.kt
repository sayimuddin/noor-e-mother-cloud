package com.nooremother.app

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings

object MedicineAlarmScheduler {
    const val PREFS = "medicine_alarm_store"
    const val KEY_IDS = "ids"

    fun schedule(context: Context, id: String, atMillis: Long) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val ids = prefs.getStringSet(KEY_IDS, mutableSetOf())?.toMutableSet() ?: mutableSetOf()
        ids.add(id); prefs.edit().putStringSet(KEY_IDS, ids).putLong("time_$id", atMillis).putBoolean("active_$id", true).apply()
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !manager.canScheduleExactAlarms()) {
            val settings = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(settings); return
        }
        val intent = Intent(context, MedicineAlarmReceiver::class.java).putExtra("id", id)
        val pi = PendingIntent.getBroadcast(context, id.hashCode(), intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        manager.setAlarmClock(AlarmManager.AlarmClockInfo(atMillis, null), pi)
    }

    fun cancel(context: Context, id: String) {
        val manager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, MedicineAlarmReceiver::class.java).putExtra("id", id)
        val pi = PendingIntent.getBroadcast(context, id.hashCode(), intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        manager.cancel(pi)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean("active_$id", false).apply()
    }

    fun rescheduleAll(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        prefs.getStringSet(KEY_IDS, emptySet())?.forEach { id ->
            val at = prefs.getLong("time_$id", 0L)
            if (prefs.getBoolean("active_$id", false) && at > System.currentTimeMillis()) schedule(context, id, at)
        }
    }

    fun acknowledge(context: Context, id: String) = cancel(context, id)
}
