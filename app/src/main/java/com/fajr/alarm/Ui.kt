package com.fajr.alarm

import android.content.Context
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.TextView

object Cfg {
    // ডেভেলপাররা: নিচের লিংকে আপনার GitHub repo-র ঠিকানা বসান
    const val GITHUB = "https://github.com/YOUR_USERNAME/fajr-alarm"
    fun p(c: Context) = c.getSharedPreferences("p", 0)
}

object Ui {
    val BG = 0xFF0B3D2E.toInt()
    val GOLD = 0xFFD4AF37.toInt()
    val CREAM = 0xFFF5EFD6.toInt()
    fun dp(c: Context, v: Int) = (v * c.resources.displayMetrics.density).toInt()
    fun text(c: Context, s: String, sp: Float, col: Int = CREAM, bold: Boolean = false) = TextView(c).apply {
        text = s; textSize = sp; setTextColor(col); gravity = Gravity.CENTER
        if (bold) setTypeface(typeface, Typeface.BOLD)
    }
    fun button(c: Context, s: String, filled: Boolean = true, f: () -> Unit) = Button(c).apply {
        text = s; textSize = 17f; isAllCaps = false
        setTextColor(if (filled) BG else GOLD)
        background = GradientDrawable().apply {
            cornerRadius = dp(c, 28).toFloat()
            if (filled) setColor(GOLD) else { setColor(Color.TRANSPARENT); setStroke(dp(c, 2), GOLD) }
        }
        setOnClickListener { f() }
    }
}

class CircleOverlay(c: Context, private val light: Boolean) : View(c) {
    private val clear = Paint(Paint.ANTI_ALIAS_FLAG).apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR) }
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 8f; color = Ui.GOLD }
    override fun onDraw(cv: Canvas) {
        val sc = cv.saveLayer(0f, 0f, width.toFloat(), height.toFloat(), null)
        cv.drawColor(if (light) 0xFFFFFBEA.toInt() else 0xE60B3D2E.toInt())
        val r = minOf(width, height) * 0.36f
        cv.drawCircle(width / 2f, height / 2f, r, clear)
        cv.restoreToCount(sc)
        cv.drawCircle(width / 2f, height / 2f, r, ring)
    }
}
