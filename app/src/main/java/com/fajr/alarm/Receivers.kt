package com.fajr.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.core.content.ContextCompat

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        ContextCompat.startForegroundService(c, Intent(c, AlarmService::class.java))
        Scheduler.schedule(c) // পরের দিনের জন্য
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        if (Scheduler.isOn(c)) Scheduler.schedule(c)
    }
}

class SleepReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val b = c.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val lvl = b?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = b?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val pct = if (lvl < 0) 100 else lvl * 100 / scale
        val plugged = (b?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0) != 0
        var msg = "ঘুমানোর সময় হয়েছে। আয়াতুল কুরসী ও দরূদ শরীফ পড়ে ঘুমান।"
        if (!plugged && pct < 60) msg += "\n🔋 ফোনে চার্জ আছে $pct%। ফজরের অ্যালার্মের জন্য এখনই চার্জে দিন।"
        val nm = c.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("s", "ঘুমের রিমাইন্ডার", NotificationManager.IMPORTANCE_HIGH))
        val pi = PendingIntent.getActivity(c, 3, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        nm.notify(
            2, Notification.Builder(c, "s").setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                .setContentTitle("🌙 ঘুমের সময়").setContentText(msg)
                .setStyle(Notification.BigTextStyle().bigText(msg))
                .setContentIntent(pi).setAutoCancel(true).build()
        )
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val b = c.registerReceiver(null, android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED)) ?: return
        val level = b.getIntExtra("level", 100) * 100 / b.getIntExtra("scale", 100).coerceAtLeast(1)
        if (level >= 60 || b.getIntExtra("plugged", 0) != 0) return // চার্জ যথেষ্ট থাকলে কিছু বলবে না
        val nm = c.getSystemService(android.app.NotificationManager::class.java)
        nm.createNotificationChannel(android.app.NotificationChannel("r", "Reminder", android.app.NotificationManager.IMPORTANCE_HIGH))
        val msg = "আপনার ঘুমানোর সময় হয়েছে। আয়াতুল কুরসী ও দুরূদ পড়ুন এবং ফোনে যথেষ্ট চার্জ দিন (এখন $level%), নাহলে ফজরের অ্যালার্ম বাজবে না।"
        nm.notify(2, android.app.Notification.Builder(c, "r").setSmallIcon(android.R.drawable.ic_lock_idle_low_battery)
            .setContentTitle("🌙 ঘুমানোর সময়").setContentText(msg)
            .setStyle(android.app.Notification.BigTextStyle().bigText(msg)).setAutoCancel(true).build())
    }
}
