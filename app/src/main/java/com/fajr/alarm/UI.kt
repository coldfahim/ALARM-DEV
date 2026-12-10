package com.fajr.alarm

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.widget.*

object UI {
    const val BG1 = 0xFF0B3D2E.toInt()
    const val BG2 = 0xFF04211A.toInt()
    const val GOLD = 0xFFD4AF37.toInt()
    const val CREAM = 0xFFF5EFD8.toInt()

    fun dp(c: Context, n: Int) = (n * c.resources.displayMetrics.density).toInt()
    fun bg() = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(BG1, BG2))

    fun text(c: Context, s: String, size: Float, color: Int = CREAM, bold: Boolean = false, g: Int = Gravity.CENTER) =
        TextView(c).apply {
            text = s; textSize = size; setTextColor(color); gravity = g
            if (bold) setTypeface(typeface, Typeface.BOLD)
        }

    fun button(c: Context, s: String, filled: Boolean = true, f: () -> Unit) = Button(c).apply {
        text = s; isAllCaps = false; textSize = 17f
        setTextColor(if (filled) BG2 else GOLD)
        background = GradientDrawable().apply {
            cornerRadius = dp(c, 28).toFloat()
            if (filled) setColor(GOLD) else { setColor(Color.TRANSPARENT); setStroke(dp(c, 2), GOLD) }
        }
        setOnClickListener { f() }
    }

    fun lp(c: Context, top: Int = 12) = LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(c, top) }
}
