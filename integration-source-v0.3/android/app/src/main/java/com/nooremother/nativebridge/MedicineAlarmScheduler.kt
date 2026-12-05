package com.nooremother.nativebridge

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build

object MedicineAlarmScheduler {
    fun schedule(context: Context, item: MedicineAlarmStore.Item) {
        MedicineAlarmStore.put(context,item.copy(active=true))
        scheduleAt(context,item.id,item.triggerAt)
    }
    internal fun scheduleAt(context: Context,id:Int,at:Long) {
        val am=context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi=PendingIntent.getBroadcast(context,id,Intent(context,MedicineAlarmReceiver::class.java).putExtra("id",id),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) {
            // UI must direct the user to Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM.
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,pi)
        } else am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,at,pi)
    }
    fun cancel(context:Context,id:Int) {
        val am=context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi=PendingIntent.getBroadcast(context,id,Intent(context,MedicineAlarmReceiver::class.java).putExtra("id",id),PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        am.cancel(pi); MedicineAlarmStore.deactivate(context,id)
    }
    fun rescheduleAll(context:Context) { MedicineAlarmStore.all(context).filter{it.active}.forEach { item -> scheduleAt(context,item.id,maxOf(item.triggerAt,System.currentTimeMillis()+1000)) } }
}
