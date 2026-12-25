package com.eggfine.xgo.navigation

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.content.res.ColorStateList
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.eggfine.xgo.DrawerItem

/** Runs in X with platform widgets only. The row scrolls with the native profile. */
internal class ProfileMenuView(context: Context) : HorizontalScrollView(context) {
    private val row = LinearLayout(context)
    private var current = emptyList<DrawerItem>()
    private var currentLanguage = ""
    private var open: ((DrawerItem) -> Boolean)? = null

    init {
        isHorizontalScrollBarEnabled = false
        isSaveEnabled = false
        val gap = context.dp(12f)
        row.setPadding(gap, 0, gap, context.dp(6f))
        addView(row, FrameLayout.LayoutParams(-2, -2))
    }

    fun bind(items: List<DrawerItem>, onOpen: (DrawerItem) -> Boolean) {
        open = onOpen
        val language = resources.configuration.locales[0].language
        if (current == items && currentLanguage == language) return
        current = items
        currentLanguage = language
        row.removeAllViews()
        val color = if (context.night) Color.WHITE else Color.rgb(15, 20, 25)
        items.forEach { item ->
            val button = TextView(context).apply {
                text = item.label(language)
                setTextColor(color)
                textSize = 14f
                gravity = Gravity.CENTER
                minimumWidth = context.dp(64f)
                val side = context.dp(15f)
                setPadding(side, 0, side, 0)
                val shape = GradientDrawable().apply {
                    cornerRadius = context.dp(18f).toFloat()
                    setColor(if (context.night) 0xFF202327.toInt() else 0xFFEFF3F4.toInt())
                }
                background = RippleDrawable(ColorStateList.valueOf(0x247F929D), shape, null)
                isFocusable = true
                setOnClickListener {
                    if (open?.invoke(item) != true) {
                        Toast.makeText(context, com.eggfine.xgo.Label.UNAVAILABLE.text(language), Toast.LENGTH_SHORT).show()
                    }
                }
            }
            row.addView(button, LinearLayout.LayoutParams(-2, context.dp(42f)).apply {
                marginEnd = context.dp(8f)
            })
        }
    }
}
