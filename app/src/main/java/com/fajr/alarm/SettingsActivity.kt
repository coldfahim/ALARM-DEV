package com.fajr.alarm

import android.content.Intent
import android.media.RingtoneManager
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat

class SettingsActivity : AppCompatActivity() {
    private lateinit var toneLbl: TextView

    private val pickFile = registerForActivityResult(ActivityResultContracts.OpenDocument()) { u: Uri? ->
        if (u != null) {
            try { contentResolver.takePersistableUriPermission(u, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) {}
            setTone(u.toString(), u.lastPathSegment ?: "নিজের ফাইল")
        }
    }
    private val pickRt = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        @Suppress("DEPRECATION")
        val u = r.data?.getParcelableExtra<Uri>(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
        if (u != null) setTone(u.toString(), RingtoneManager.getRingtone(this, u)?.getTitle(this) ?: "সিস্টেম রিংটোন")
    }

    private fun setTone(uri: String?, name: String) {
        Cfg.p(this).edit().putString("tone", uri).putString("toneName", name).apply(); showTone()
    }
    private fun showTone() { toneLbl.text = "বর্তমান: " + (Cfg.p(this).getString("toneName", null) ?: "ডিফল্ট অ্যালার্ম") }

    private fun sw(label: String, key: String, def: Boolean) = SwitchCompat(this).apply {
        text = label; textSize = 16f; setTextColor(Ui.CREAM)
        isChecked = Cfg.p(this@SettingsActivity).getBoolean(key, def)
        setPadding(0, Ui.dp(this@SettingsActivity, 10), 0, Ui.dp(this@SettingsActivity, 10))
        setOnCheckedChangeListener { _, v -> Cfg.p(this@SettingsActivity).edit().putBoolean(key, v).apply() }
    }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        window.statusBarColor = Ui.BG
        val d = { v: Int -> Ui.dp(this, v) }
        fun head(s: String) = Ui.text(this, s, 18f, Ui.GOLD, true).apply { gravity = android.view.Gravity.START; setPadding(0, d(24), 0, d(8)) }
        fun lp() = LinearLayout.LayoutParams(-1, d(52)).apply { topMargin = d(8) }
        toneLbl = Ui.text(this, "", 15f).apply { gravity = android.view.Gravity.START }
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(d(24), d(32), d(24), d(32))
            addView(Ui.button(this@SettingsActivity, "← ফিরে যান", false) { finish() }, lp())
            addView(head("🔔 অ্যালার্মের রিংটোন")); addView(toneLbl)
            addView(Ui.button(this@SettingsActivity, "সিস্টেম রিংটোন বাছুন") {
                pickRt.launch(Intent(RingtoneManager.ACTION_RINGTONE_PICKER)
                    .putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_ALARM or RingtoneManager.TYPE_RINGTONE))
            }, lp())
            addView(Ui.button(this@SettingsActivity, "নিজের অডিও ফাইল (আযান ইত্যাদি)") { pickFile.launch(arrayOf("audio/*")) }, lp())
            addView(Ui.button(this@SettingsActivity, "ডিফল্টে ফেরান", false) { setTone(null, "ডিফল্ট অ্যালার্ম") }, lp())
            addView(head("📷 ক্যামেরা ও আলো"))
            addView(sw("স্ক্রিনের উজ্জ্বলতা সর্বোচ্চ", "bright", true))
            addView(sw("রিং-লাইট (চারপাশে সাদা আলো)", "ringlight", false))
            addView(sw("ডান-বাম ঘোরানো উল্টো করুন (ভুল দিক ধরলে)", "swap", false))
            addView(head("🤲 ওপেন সোর্স"))
            addView(Ui.text(this@SettingsActivity, "কোড সবার জন্য উন্মুক্ত। উম্মাহর কল্যাণে নিজের মতো উন্নত করুন।", 14f).apply { gravity = android.view.Gravity.START })
            addView(Ui.button(this@SettingsActivity, "GitHub-এ কোড দেখুন") {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(Cfg.GITHUB)))
            }, lp())
        }
        setContentView(ScrollView(this).apply { setBackgroundColor(Ui.BG); addView(col) })
        showTone()
    }
}
