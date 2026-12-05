package com.nooremother.app

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat

class MedicineAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getStringExtra("id") ?: return
        val prefs = context.getSharedPreferences(MedicineAlarmScheduler.PREFS, Context.MODE_PRIVATE)
        if (!prefs.getBoolean("active_$id", false)) return
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= 26) nm.createNotificationChannel(NotificationChannel("medicine", "Medicine reminders", NotificationManager.IMPORTANCE_HIGH))
        val ack = Intent(context, AlarmActionReceiver::class.java).setAction("ACK").putExtra("id", id)
        val ackPi = PendingIntent.getBroadcast(context, id.hashCode()+1, ack, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val open = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val notification = NotificationCompat.Builder(context, "medicine")
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("ওষুধ খাওয়ার সময় হয়েছে")
            .setContentText("ওষুধ খাওয়ার পর Taken চাপুন। না হলে ৫ মিনিট পর আবার মনে করানো হবে।")
            .setPriority(NotificationCompat.PRIORITY_MAX).setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(false).setOngoing(true).setContentIntent(open)
            .addAction(android.R.drawable.checkbox_on_background, "Taken", ackPi).build()
        nm.notify(id.hashCode(), notification)
        // Chain exact alarm every 5 minutes until acknowledgement.
        MedicineAlarmScheduler.schedule(context, id, System.currentTimeMillis() + 5 * 60 * 1000L)
    }
}
