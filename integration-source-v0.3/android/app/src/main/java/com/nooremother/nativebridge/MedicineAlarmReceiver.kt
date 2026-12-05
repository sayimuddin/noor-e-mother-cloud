package com.nooremother.nativebridge

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat

class MedicineAlarmReceiver: BroadcastReceiver() {
    override fun onReceive(context:Context,intent:Intent) {
        val id=intent.getIntExtra("id",-1); val item=MedicineAlarmStore.all(context).firstOrNull{it.id==id && it.active} ?: return
        val nm=context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if(Build.VERSION.SDK_INT>=26) nm.createNotificationChannel(NotificationChannel("medicine_reminders","Medicine reminders",NotificationManager.IMPORTANCE_HIGH))
        val taken=PendingIntent.getBroadcast(context,id*10+1,Intent(context,MedicineActionReceiver::class.java).putExtra("id",id).putExtra("action","taken"),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val skipped=PendingIntent.getBroadcast(context,id*10+2,Intent(context,MedicineActionReceiver::class.java).putExtra("id",id).putExtra("action","skip"),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val n=NotificationCompat.Builder(context,"medicine_reminders").setSmallIcon(android.R.drawable.ic_lock_idle_alarm).setContentTitle("ওষুধ খাওয়ার সময়").setContentText("${item.name} · ${item.dose}").setPriority(NotificationCompat.PRIORITY_MAX).setCategory(NotificationCompat.CATEGORY_ALARM).setAutoCancel(false).addAction(0,"খেয়েছি",taken).addAction(0,"বাদ দিন",skipped).build()
        nm.notify(id,n)
        // Repeat every five minutes until user acknowledges. This is a new one-shot alarm, not an inexact repeating alarm.
        MedicineAlarmScheduler.scheduleAt(context,id,System.currentTimeMillis()+5*60*1000L)
    }
}
class MedicineActionReceiver: BroadcastReceiver() {
    override fun onReceive(context:Context,intent:Intent) {
        val id=intent.getIntExtra("id",-1); if(id<0)return
        MedicineAlarmScheduler.cancel(context,id)
        val nm=context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager; nm.cancel(id)
        // TODO: write taken/skipped event to Firestore using the signed-in app repository.
    }
}
class MedicineBootReceiver: BroadcastReceiver() {
    override fun onReceive(context:Context,intent:Intent) { if(intent.action==Intent.ACTION_BOOT_COMPLETED || intent.action==Intent.ACTION_MY_PACKAGE_REPLACED) MedicineAlarmScheduler.rescheduleAll(context) }
}
