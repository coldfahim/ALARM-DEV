package com.fajr.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.location.Location
import android.location.LocationManager
import com.batoulapps.adhan.CalculationMethod
import com.batoulapps.adhan.Coordinates
import com.batoulapps.adhan.PrayerTimes
import com.batoulapps.adhan.data.DateComponents
import java.util.Date

object Scheduler {
    fun p(c: Context): SharedPreferences = c.getSharedPreferences("p", 0)

    fun saveLoc(c: Context, l: Location) {
        p(c).edit().putFloat("lat", l.latitude.toFloat()).putFloat("lon", l.longitude.toFloat())
            .putBoolean("has", true).apply()
    }

    @Suppress("MissingPermission")
    private fun lastKnown(c: Context) {
        try {
            val lm = c.getSystemService(LocationManager::class.java)
            lm.getProviders(true).mapNotNull { lm.getLastKnownLocation(it) }.maxByOrNull { it.time }
                ?.let { saveLoc(c, it) }
        } catch (_: Exception) {}
    }

    fun hasLoc(c: Context) = p(c).getBoolean("has", false)

    fun locText(c: Context): String {
        val q = p(c)
        return if (hasLoc(c)) "📍 আপনার লোকেশন: %.2f, %.2f".format(q.getFloat("lat", 0f), q.getFloat("lon", 0f))
        else "📍 লোকেশন পাওয়া যায়নি, ঢাকার সময় দেখানো হচ্ছে"
    }

    private fun coords(c: Context): Coordinates {
        val q = p(c)
        return if (hasLoc(c)) Coordinates(q.getFloat("lat", 0f).toDouble(), q.getFloat("lon", 0f).toDouble())
        else Coordinates(23.8103, 90.4125)
    }

    fun nextFajr(c: Context, after: Long = System.currentTimeMillis()): Long {
        val co = coords(c)
        for (d in 0..2) {
            val day = Date(after + d * 86400000L)
            val t = PrayerTimes(co, DateComponents.from(day), CalculationMethod.KARACHI.parameters).fajr.time
            if (t > after) return t
        }
        return after + 86400000L
    }

    private fun pend(c: Context, code: Int, cls: Class<*>) = PendingIntent.getBroadcast(
        c, code, Intent(c, cls), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    fun schedule(c: Context) {
        lastKnown(c)
        val am = c.getSystemService(AlarmManager::class.java)
        val now = System.currentTimeMillis()
        val t = nextFajr(c, now + 60000)
        val pi = pend(c, 1, AlarmReceiver::class.java)
        am.setAlarmClock(AlarmManager.AlarmClockInfo(t, pi), pi)
        // ঘুমের রিমাইন্ডার: ফজরের N ঘণ্টা আগে
        val s = t - p(c).getInt("sleep_h", 6) * 3600000L
        val sp = pend(c, 4, SleepReceiver::class.java)
        if (s > now) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, s, sp) else am.cancel(sp)
        p(c).edit().putBoolean("on", true).apply()
    }

    fun cancel(c: Context) {
        val am = c.getSystemService(AlarmManager::class.java)
        am.cancel(pend(c, 1, AlarmReceiver::class.java))
        am.cancel(pend(c, 4, SleepReceiver::class.java))
        p(c).edit().putBoolean("on", false).apply()
    }

    fun isOn(c: Context) = p(c).getBoolean("on", false)
}
