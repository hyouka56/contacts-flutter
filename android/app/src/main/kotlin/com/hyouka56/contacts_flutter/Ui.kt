package com.hyouka56.contacts_flutter

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.view.Gravity
import android.widget.ImageView
import android.widget.TextView

val AVATAR = Color.rgb(21, 21, 21)
val LINE = Color.argb(61, 255, 255, 255)
val BORDER = Color.argb(138, 255, 255, 255)

fun Context.dp(value: Int) = (value * resources.displayMetrics.density).toInt()

fun bold() = Typeface.create("sans-serif", Typeface.BOLD)
fun medium() = Typeface.create("sans-serif-medium", Typeface.NORMAL)

fun Context.label(value: String, size: Float, face: Typeface = Typeface.DEFAULT) = TextView(this).apply {
    text = value
    textSize = size
    typeface = face
    setTextColor(Color.WHITE)
}

fun Context.box(fill: Int, radius: Int, stroke: Int? = null) = GradientDrawable().apply {
    setColor(fill)
    cornerRadius = dp(radius).toFloat()
    if (stroke != null) setStroke(dp(1), stroke)
}

fun Context.fieldBackground() = StateListDrawable().apply {
    addState(intArrayOf(android.R.attr.state_focused), box(Color.BLACK, 16, Color.WHITE))
    addState(intArrayOf(), box(Color.BLACK, 16, BORDER))
}

fun Context.icon(res: Int, tint: Int = Color.WHITE) = ImageView(this).apply {
    setImageResource(res)
    setColorFilter(tint)
}

fun Context.avatar(content: String, size: Float) = label(content, size, medium()).apply {
    gravity = Gravity.CENTER
    background = box(AVATAR, 100)
}
