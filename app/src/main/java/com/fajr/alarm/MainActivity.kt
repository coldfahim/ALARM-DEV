package com.fajr.alarm

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationManager
import android.content.Intent
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {
    private lateinit var time: TextView
    private lateinit var sub: TextView
    private lateinit var toggle: Button

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        window.statusBarColor = Ui.BG
        val d = { v: Int -> Ui.dp(this, v) }
        fun spacer() = View(this).apply { layoutParams = LinearLayout.LayoutParams(1, 0, 1f) }
        val gear = Ui.text(this, "⚙", 30f, Ui.GOLD).apply {
            gravity = Gravity.END; setPadding(d(12), d(8), d(12), d(8))
            setOnClickListener { startActivity(Intent(this@MainActivity, SettingsActivity::class.java)) }
        }
        time = Ui.text(this, "--:--", 56f, Ui.CREAM, true)
        sub = Ui.text(this, "", 16f, Ui.GOLD)
        toggle = Ui.button(this, "") { if (Scheduler.isOn(this)) { Scheduler.cancel(this); refresh() } else enable() }
        val test = Ui.text(this, "পরীক্ষা করুন", 14f, Ui.GOLD).apply {
            setPadding(d(12), d(16), d(12), d(8))
            setOnClickListener {
                ContextCompat.startForegroundService(this@MainActivity, Intent(this@MainActivity, AlarmService::class.java))
                startActivity(Intent(this@MainActivity, AlarmActivity::class.java))
            }
        }
        setContentView(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setBackgroundColor(Ui.BG)
            setPadding(d(24), d(40), d(24), d(24))
            addView(gear, LinearLayout.LayoutParams(-1, -2))
            addView(spacer())
            addView(Ui.text(this@MainActivity, "بِسْمِ ٱللَّٰهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ", 22f, Ui.CREAM))
            addView(Ui.text(this@MainActivity, "☪", 64f, Ui.GOLD))
            addView(Ui.text(this@MainActivity, "পরবর্তী ফজর", 18f, Ui.GOLD))
            addView(time); addView(sub)
            addView(spacer())
            addView(toggle, LinearLayout.LayoutParams(-1, d(60)))
            addView(test, LinearLayout.LayoutParams(-1, -2))
        })
    }

    override fun onResume() { super.onResume(); refresh() }

    private fun enable() = requestPermissions(
        arrayOf(
            Manifest.permission.CAMERA, Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.POST_NOTIFICATIONS
        ), 1
    )

    override fun onRequestPermissionsResult(rc: Int, p: Array<out String>, r: IntArray) {
        super.onRequestPermissionsResult(rc, p, r)
        Scheduler.schedule(this); locate()
        if (Build.VERSION.SDK_INT >= 34 && !getSystemService(NotificationManager::class.java).canUseFullScreenIntent())
            startActivity(Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT, Uri.parse("package:$packageName")))
        refresh()
    }

    @SuppressLint("MissingPermission")
    private fun locate() {
        try {
            val lm = getSystemService(LocationManager::class.java)
            val prov = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)
                .firstOrNull { lm.isProviderEnabled(it) } ?: return
            LocationManagerCompat.getCurrentLocation(lm, prov, null, ContextCompat.getMainExecutor(this)) { l ->
                if (l != null) { Scheduler.saveLoc(this, l); Scheduler.schedule(this); refresh() }
            }
        } catch (_: Exception) {}
    }

    private fun refresh() {
        val on = Scheduler.isOn(this)
        time.text = if (on) SimpleDateFormat("hh:mm a", Locale("bn")).format(Date(Scheduler.nextFajr(this))) else "--:--"
        sub.text = when {
            !on -> "অ্যালার্ম বন্ধ আছে"
            Scheduler.hasLoc(this) -> "আপনার লোকেশন অনুযায়ী"
            else -> "ঢাকার সময় (লোকেশন এখনো পাওয়া যায়নি)"
        }
        toggle.text = if (on) "অ্যালার্ম বন্ধ করুন" else "অ্যালার্ম চালু করুন"
    }
}
